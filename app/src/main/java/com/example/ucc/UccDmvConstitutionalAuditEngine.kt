package com.example.ucc

import android.content.Context
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID

private const val DMV_PREFS = "anika_ucc_dmv_constitutional_audit"
private const val KEY_DMV_CONTROLS = "dmv_audit_controls_json"
private const val KEY_DMV_PACKETS = "dmv_constitutional_packets_json"

enum class Ucc9CollateralType(
    val label: String,
    val primaryPerfectionMethod: String,
    val citation: String,
    val ucc1EffectiveAlone: Boolean,
    val warningNote: String,
) {
    TITLED_MOTOR_VEHICLE(
        label = "Titled Motor Vehicle",
        primaryPerfectionMethod = "Lien Notation on DMV Certificate of Title",
        citation = "UCC § 9-311(a)(2)",
        ucc1EffectiveAlone = false,
        warningNote = "A UCC-1 financing statement does NOT perfect a lien on a titled motor vehicle (unless dealer inventory).",
    ),
    DEALER_INVENTORY_VEHICLE(
        label = "Dealer Inventory Vehicle",
        primaryPerfectionMethod = "UCC-1 Financing Statement (Floor-Plan Exception)",
        citation = "UCC §§ 9-310, 9-311(d)",
        ucc1EffectiveAlone = true,
        warningNote = "Valid only while held for sale/lease by a person in the business of selling goods of that kind.",
    ),
    CONSUMER_GOODS_PMSI(
        label = "Consumer Goods (PMSI)",
        primaryPerfectionMethod = "Automatic Perfection on Attachment",
        citation = "UCC § 9-309(1)",
        ucc1EffectiveAlone = true,
        warningNote = "Automatic perfection does NOT apply to titled motor vehicles or fixtures.",
    ),
    EQUIPMENT_GENERAL_INTANGIBLES(
        label = "Equipment / General Intangibles",
        primaryPerfectionMethod = "UCC-1 Financing Statement (State SOS)",
        citation = "UCC § 9-310(a)",
        ucc1EffectiveAlone = true,
        warningNote = "Must file in debtor's location (individual's principal residence or registered org's state).",
    ),
    DEPOSIT_ACCOUNT(
        label = "Deposit Account",
        primaryPerfectionMethod = "Control (DACA / Bank as Secured Party)",
        citation = "UCC §§ 9-104, 9-312(b)(1), 9-314",
        ucc1EffectiveAlone = false,
        warningNote = "A UCC-1 filing alone is INEFFECTIVE to perfect a security interest in a deposit account.",
    ),
    CONTROLLABLE_ELECTRONIC_RECORD(
        label = "Electronic Record (2022 Art. 12 CER)",
        primaryPerfectionMethod = "Exclusive Electronic Control (beats filing)",
        citation = "UCC §§ 9-314, 9-326A, 12-105",
        ucc1EffectiveAlone = true,
        warningNote = "UCC-1 filing perfects, but a secured party with 'control' takes priority under § 9-326A.",
    ),
    PAPER_PROMISSORY_NOTE(
        label = "Paper Promissory Note / Instrument",
        primaryPerfectionMethod = "Possession (beats filing for purchasers)",
        citation = "UCC §§ 9-313, 9-330(d)",
        ucc1EffectiveAlone = true,
        warningNote = "Filing perfects, but physical possession protects against competing purchasers.",
    ),
}

enum class Ucc9LapseStatus(val label: String) {
    ACTIVE("ACTIVE"),
    CONTINUATION_WINDOW_OPEN("CONTINUATION WINDOW OPEN"),
    LAPSED("LAPSED"),
    INVALID_DATE("INVALID DATE"),
}

data class Ucc9PerfectionAuditResult(
    val collateralType: Ucc9CollateralType,
    val debtorNameMatchExact: Boolean,
    val debtorNameDiagnostic: String,
    val lapseStatus: Ucc9LapseStatus,
    val lapseDateIso: String,
    val continuationWindowStartIso: String,
    val daysUntilLapse: Long?,
    val authorizedByDebtor: Boolean,
    val overallCompliant: Boolean,
    val findings: List<String>,
    val reportSha256: String,
)

data class VinDecodeResult(
    val normalizedVin: String,
    val isValidLength: Boolean,
    val hasValidCharacters: Boolean,
    val expectedCheckDigit: Char?,
    val actualCheckDigit: Char?,
    val isCheckDigitValid: Boolean,
    val regionLabel: String,
    val modelYearDisplay: String,
    val summary: String,
)

data class NhtsaVinApiResult(
    val ok: Boolean,
    val vin: String,
    val summary: String,
    val make: String = "",
    val model: String = "",
    val modelYear: String = "",
    val vehicleType: String = "",
    val plantCountry: String = "",
)

enum class DmvControlStatus(val label: String) {
    PENDING("PENDING"),
    PASS("PASS"),
    DEFICIENT("DEFICIENT"),
}

data class DmvAuditControl(
    val id: String,
    val title: String,
    val authority: String,
    val requirement: String,
    val status: DmvControlStatus,
    val updatedAtUtc: String,
)

data class ConstitutionalPrincipleCard(
    val amendmentOrStatute: String,
    val leadingAuthority: String,
    val dmvAndCommercialRule: String,
)

data class DmvConstitutionalReviewInput(
    val subjectLabel: String,
    val writtenNoticeProvided: Boolean,
    val hearingOpportunityProvided: Boolean,
    val stopHadReasonableSuspicionOrCheckpoint: Boolean,
    val dppaPermissibleUseCited: Boolean,
    val vehicleModelYear: Int,
    val odometerDisclosureProvided: Boolean,
    val currentYear: Int = 2026,
)

data class DmvConstitutionalReviewPacket(
    val id: String,
    val subjectLabel: String,
    val status: String, // COMPLIANT, DUE_PROCESS_REVIEW, VIOLATION_FLAGGED
    val odometerRequired: Boolean,
    val findings: List<String>,
    val recommendedActions: List<String>,
    val createdAtUtc: String,
    val packetText: String,
    val sha256: String,
)

data class OfficialUccDmvLink(
    val title: String,
    val subtitle: String,
    val url: String,
)

object UccDmvConstitutionalAuditEngine {

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    val constitutionalPrinciples: List<ConstitutionalPrincipleCard> = listOf(
        ConstitutionalPrincipleCard(
            amendmentOrStatute = "14th Amendment · Procedural Due Process",
            leadingAuthority = "Bell v. Burson, 402 U.S. 535 (1971); Mackey v. Montrym, 443 U.S. 1 (1979)",
            dmvAndCommercialRule = "An issued driver's license is a protected entitlement. Suspension requires timely notice and a meaningful opportunity for a hearing (pre-suspension or prompt post-suspension).",
        ),
        ConstitutionalPrincipleCard(
            amendmentOrStatute = "4th Amendment · Searches & Seizures",
            leadingAuthority = "Delaware v. Prouse, 440 U.S. 648 (1979)",
            dmvAndCommercialRule = "Random traffic stops purely to check license or registration without reasonable articulable suspicion (or neutral checkpoint rules) are unconstitutional.",
        ),
        ConstitutionalPrincipleCard(
            amendmentOrStatute = "5th Amendment · Self-Incrimination",
            leadingAuthority = "U.S. Const. amend. V; Schmerber v. California, 384 U.S. 757 (1966)",
            dmvAndCommercialRule = "Protects against compelled testimonial self-incrimination in criminal proceedings, distinct from non-testimonial regulatory records or implied-consent statutes.",
        ),
        ConstitutionalPrincipleCard(
            amendmentOrStatute = "10th Amendment · State Police Power",
            leadingAuthority = "Hendrick v. Maryland, 235 U.S. 610 (1915); Reitz v. Mealey, 314 U.S. 33 (1941)",
            dmvAndCommercialRule = "States possess constitutional authority to license drivers and register vehicles operating on public highways, always bounded by Due Process and Equal Protection.",
        ),
        ConstitutionalPrincipleCard(
            amendmentOrStatute = "DPPA · 18 U.S.C. § 2721",
            leadingAuthority = "Driver's Privacy Protection Act",
            dmvAndCommercialRule = "Restricts disclosure of personal information from state DMV records except for enumerated statutory permissible uses (e.g., government functions, litigation, consented release).",
        ),
    )

    val officialLinks: List<OfficialUccDmvLink> = listOf(
        OfficialUccDmvLink(
            title = "U.S. Constitution — 14th Amendment (Cornell LII)",
            subtitle = "Procedural Due Process & Equal Protection clause text and annotations",
            url = "https://www.law.cornell.edu/constitution/amendmentxiv",
        ),
        OfficialUccDmvLink(
            title = "UCC Article 9 — Secured Transactions (Cornell LII)",
            subtitle = "Full text of §§ 9-311 (titles), 9-503 (debtor names), 9-515 (5-year lapse)",
            url = "https://www.law.cornell.edu/ucc/9",
        ),
        OfficialUccDmvLink(
            title = "NHTSA vPIC Official VIN Decoder",
            subtitle = "Federal vehicle specification and check-digit verification database",
            url = "https://vpic.nhtsa.dot.gov/decoder/",
        ),
        OfficialUccDmvLink(
            title = "NMVTIS National Title Information System",
            subtitle = "Official DOJ salvage, rebuilt, flood, and total-loss brand verification",
            url = "https://vehiclehistory.bja.ojp.gov/",
        ),
        OfficialUccDmvLink(
            title = "Federal Odometer Statute (49 U.S.C. § 32705)",
            subtitle = "20-year odometer disclosure rule for model year 2011 and newer vehicles",
            url = "https://www.law.cornell.edu/uscode/text/49/32705",
        ),
        OfficialUccDmvLink(
            title = "DPPA — 18 U.S.C. § 2721",
            subtitle = "Federal limits on disclosure of personal DMV motor vehicle records",
            url = "https://www.law.cornell.edu/uscode/text/18/2721",
        ),
    )

    // -------------------------------------------------------------------------
    // 1. UCC Article 9 Perfection, Alt-A Name Match & 5-Year Lapse Engine
    // -------------------------------------------------------------------------

    fun evaluateUcc9Perfection(
        collateralType: Ucc9CollateralType,
        filingDebtorName: String,
        driversLicenseExactName: String,
        filingDateIso: String,
        authorizedByDebtor: Boolean,
        referenceDateIso: String = "2026-12-30",
    ): Ucc9PerfectionAuditResult {
        val findings = mutableListOf<String>()

        if (!collateralType.ucc1EffectiveAlone) {
            findings.add("UCC-1 ALONE INEFFECTIVE (${collateralType.citation}): ${collateralType.warningNote}")
        } else {
            findings.add("Perfection path (${collateralType.citation}): ${collateralType.primaryPerfectionMethod}.")
        }

        val cleanFiling = normalizeSpaces(filingDebtorName)
        val cleanDl = normalizeSpaces(driversLicenseExactName)
        val nameMatch = cleanFiling.isNotEmpty() && cleanDl.isNotEmpty() && cleanFiling.equals(cleanDl, ignoreCase = true)
        val nameDiag = when {
            cleanDl.isEmpty() -> "No unexpired Driver's License / State ID name entered for § 9-503 Alt. A check."
            nameMatch -> "EXACT MATCH under UCC § 9-503(a)(4) Alternative A (unexpired DL/ID standard)."
            else -> "MISMATCH — '$cleanFiling' does not match DL/ID '$cleanDl'. Filing may be seriously misleading under § 9-506."
        }
        if (!nameMatch && cleanDl.isNotEmpty()) {
            findings.add("UCC § 9-503(a)(4) Alt. A mismatch risks rendering UCC-1 unperfected.")
        }

        val (lapseStatus, lapseIso, windowIso, daysRemaining) = runCatching {
            val filed = LocalDate.parse(filingDateIso.trim())
            val ref = LocalDate.parse(referenceDateIso.trim())
            val lapse = filed.plusYears(5)
            val windowStart = lapse.minusMonths(6)
            val days = ChronoUnit.DAYS.between(ref, lapse)
            val status = when {
                days < 0 -> Ucc9LapseStatus.LAPSED
                !ref.isBefore(windowStart) -> Ucc9LapseStatus.CONTINUATION_WINDOW_OPEN
                else -> Ucc9LapseStatus.ACTIVE
            }
            Quad(status, lapse.toString(), windowStart.toString(), days as Long?)
        }.getOrElse {
            Quad(Ucc9LapseStatus.INVALID_DATE, "Invalid YYYY-MM-DD", "Invalid", null)
        }

        if (lapseStatus == Ucc9LapseStatus.LAPSED) {
            findings.add("Filing LAPSED under UCC § 9-515 (exceeded 5-year effective period).")
        } else if (lapseStatus == Ucc9LapseStatus.CONTINUATION_WINDOW_OPEN) {
            findings.add("6-month UCC-3 continuation window is OPEN ($daysRemaining days left).")
        }

        if (!authorizedByDebtor) {
            findings.add("UNAUTHORIZED FILING WARNING (UCC §§ 9-509, 9-513, 9-518): Filing without debtor authorization or security agreement is ineffective and may trigger statutory damages.")
        }

        val compliant = authorizedByDebtor &&
            (nameMatch || cleanDl.isEmpty()) &&
            lapseStatus != Ucc9LapseStatus.LAPSED &&
            lapseStatus != Ucc9LapseStatus.INVALID_DATE &&
            collateralType.ucc1EffectiveAlone

        val canonical = "${collateralType.name}|$cleanFiling|$cleanDl|$filingDateIso|$authorizedByDebtor|$lapseStatus|$compliant"
        return Ucc9PerfectionAuditResult(
            collateralType = collateralType,
            debtorNameMatchExact = nameMatch,
            debtorNameDiagnostic = nameDiag,
            lapseStatus = lapseStatus,
            lapseDateIso = lapseIso,
            continuationWindowStartIso = windowIso,
            daysUntilLapse = daysRemaining,
            authorizedByDebtor = authorizedByDebtor,
            overallCompliant = compliant,
            findings = findings,
            reportSha256 = sha256Hex(canonical),
        )
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun normalizeSpaces(s: String): String = s.trim().replace(Regex("\\s+"), " ")

    // -------------------------------------------------------------------------
    // 2. ISO 3779 / 49 CFR 565 17-Char VIN Validator + NHTSA vPIC Live Probe
    // -------------------------------------------------------------------------

    private val vinWeights = intArrayOf(8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2)

    private val vinTransliteration = mapOf(
        'A' to 1, 'B' to 2, 'C' to 3, 'D' to 4, 'E' to 5, 'F' to 6, 'G' to 7, 'H' to 8,
        'J' to 1, 'K' to 2, 'L' to 3, 'M' to 4, 'N' to 5, 'P' to 7, 'R' to 9,
        'S' to 2, 'T' to 3, 'U' to 4, 'V' to 5, 'W' to 6, 'X' to 7, 'Y' to 8, 'Z' to 9,
        '0' to 0, '1' to 1, '2' to 2, '3' to 3, '4' to 4, '5' to 5, '6' to 6, '7' to 7, '8' to 8, '9' to 9,
    )

    private val vinYearMap = mapOf(
        'A' to "1980 / 2010", 'B' to "1981 / 2011", 'C' to "1982 / 2012", 'D' to "1983 / 2013",
        'E' to "1984 / 2014", 'F' to "1985 / 2015", 'G' to "1986 / 2016", 'H' to "1987 / 2017",
        'J' to "1988 / 2018", 'K' to "1989 / 2019", 'L' to "1990 / 2020", 'M' to "1991 / 2021",
        'N' to "1992 / 2022", 'P' to "1993 / 2023", 'R' to "1994 / 2024", 'S' to "1995 / 2025",
        'T' to "1996 / 2026", 'V' to "1997 / 2027", 'W' to "1998 / 2028", 'X' to "1999 / 2029",
        'Y' to "2000 / 2030", '1' to "2001 / 2031", '2' to "2002 / 2032", '3' to "2003 / 2033",
        '4' to "2004 / 2034", '5' to "2005 / 2035", '6' to "2006 / 2036", '7' to "2007 / 2037",
        '8' to "2008 / 2038", '9' to "2009 / 2039",
    )

    fun validateAndDecodeVin(rawVin: String): VinDecodeResult {
        val vin = rawVin.trim().uppercase(Locale.US)
        val validLength = vin.length == 17
        val validChars = vin.isNotEmpty() && vin.all { it in vinTransliteration.keys }

        if (!validLength || !validChars) {
            return VinDecodeResult(
                normalizedVin = vin,
                isValidLength = validLength,
                hasValidCharacters = validChars,
                expectedCheckDigit = null,
                actualCheckDigit = vin.getOrNull(8),
                isCheckDigitValid = false,
                regionLabel = "Unknown",
                modelYearDisplay = "Unknown",
                summary = if (!validLength) "VIN must be exactly 17 characters (found ${vin.length})." else "VIN contains invalid character (I, O, Q and punctuation are prohibited).",
            )
        }

        var sum = 0
        for (i in 0 until 17) {
            sum += (vinTransliteration[vin[i]] ?: 0) * vinWeights[i]
        }
        val rem = sum % 11
        val expected = if (rem == 10) 'X' else ('0' + rem)
        val actual = vin[8]
        val validCheck = expected == actual

        val region = when (vin[0]) {
            '1', '4', '5' -> "United States"
            '2' -> "Canada"
            '3' -> "Mexico"
            'J' -> "Japan"
            'K' -> "South Korea"
            'L' -> "China"
            'S' -> "United Kingdom"
            'W' -> "Germany"
            'Y' -> "Sweden / Finland"
            'Z' -> "Italy"
            else -> "International (WMI ${vin.take(3)})"
        }
        val yearLabel = vinYearMap[vin[9]] ?: "Unknown"
        val summary = if (validCheck) {
            "VALID VIN — Check digit '$actual' verified (ISO 3779 / 49 CFR 565) · $region · MY $yearLabel."
        } else {
            "INVALID CHECK DIGIT — Expected '$expected' at position 9, found '$actual'."
        }

        return VinDecodeResult(
            normalizedVin = vin,
            isValidLength = true,
            hasValidCharacters = true,
            expectedCheckDigit = expected,
            actualCheckDigit = actual,
            isCheckDigitValid = validCheck,
            regionLabel = region,
            modelYearDisplay = yearLabel,
            summary = summary,
        )
    }

    suspend fun probeNhtsaVin(
        vin: String,
        transport: ConnectionHttpTransport,
    ): NhtsaVinApiResult {
        val clean = vin.trim().uppercase(Locale.US)
        val url = "https://vpic.nhtsa.dot.gov/api/vehicles/DecodeVinValues/$clean?format=json"
        val res = runCatching { transport.get(url) }.getOrElse {
            return NhtsaVinApiResult(false, clean, "Unable to reach NHTSA vPIC: ${it.message ?: "network error"}")
        }
        if (res.code !in 200..299 || res.body.isBlank()) {
            return NhtsaVinApiResult(false, clean, "NHTSA vPIC returned HTTP ${res.code}")
        }
        return runCatching {
            val results = JSONObject(res.body).optJSONArray("Results") ?: JSONArray()
            val first = results.optJSONObject(0) ?: JSONObject()
            val make = first.optString("Make", "").trim()
            val model = first.optString("Model", "").trim()
            val year = first.optString("ModelYear", "").trim()
            val type = first.optString("VehicleType", "").trim()
            val plant = first.optString("PlantCountry", "").trim()
            NhtsaVinApiResult(
                ok = true,
                vin = clean,
                summary = "NHTSA vPIC: $year $make $model ($type, $plant) [${res.latencyMs} ms]",
                make = make,
                model = model,
                modelYear = year,
                vehicleType = type,
                plantCountry = plant,
            )
        }.getOrElse {
            NhtsaVinApiResult(false, clean, "HTTP ${res.code} received but JSON parse failed.")
        }
    }

    // -------------------------------------------------------------------------
    // 3. DMV Title, Lien & Federal Odometer Audit Checklist
    // -------------------------------------------------------------------------

    fun defaultDmvControls(): List<DmvAuditControl> {
        val now = nowIso()
        return listOf(
            DmvAuditControl("dmv_title_lien", "Certificate of Title Lien Notation", "UCC § 9-311(a)(2)", "Verify secured-party lien is noted on DMV title (not solely via UCC-1).", DmvControlStatus.PENDING, now),
            DmvAuditControl("dmv_odometer_20yr", "Federal Odometer Disclosure", "49 U.S.C. § 32705 (20-Yr Rule)", "Written/electronic mileage statement required for MY 2011+ transfers.", DmvControlStatus.PENDING, now),
            DmvAuditControl("dmv_nmvtis_brand", "NMVTIS Brand / Salvage Check", "49 U.S.C. § 30502", "Screen for salvage, rebuilt, flood, junk, or lemon-law title brands.", DmvControlStatus.PENDING, now),
            DmvAuditControl("dmv_reg_insurance", "Registration & Financial Responsibility", "State Vehicle Code", "Confirm active registration plate/tab and continuous insurance proof.", DmvControlStatus.PASS, now),
            DmvAuditControl("dmv_emissions_safety", "Safety / Emissions Inspection", "State DMV / EPA", "Verify required periodic smog, OBD, or safety certificate currency.", DmvControlStatus.PENDING, now),
            DmvAuditControl("dmv_interstate_4mo", "Interstate Transfer / 4-Month Rule", "UCC § 9-337", "Audit out-of-state title re-perfection within 4 months of relocation.", DmvControlStatus.PENDING, now),
            DmvAuditControl("dmv_notice_sale", "Notice of Sale / Release of Liability", "State DMV Transfer Rule", "File seller release notice promptly to stop toll/parking liability.", DmvControlStatus.PENDING, now),
            DmvAuditControl("dmv_dppa_purpose", "DPPA Permissible-Use Record Request", "18 U.S.C. § 2721", "Confirm statutory permissible use before requesting personal DMV data.", DmvControlStatus.PASS, now),
        )
    }

    fun loadDmvControls(context: Context): List<DmvAuditControl> {
        val raw = context.getSharedPreferences(DMV_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DMV_CONTROLS, null) ?: return defaultDmvControls()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val status = runCatching { DmvControlStatus.valueOf(obj.getString("status")) }
                    .getOrDefault(DmvControlStatus.PENDING)
                DmvAuditControl(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    authority = obj.optString("authority", "DMV"),
                    requirement = obj.optString("requirement", ""),
                    status = status,
                    updatedAtUtc = obj.optString("updatedAtUtc", nowIso()),
                )
            }
            if (parsed.isEmpty()) defaultDmvControls() else parsed
        }.getOrDefault(defaultDmvControls())
    }

    fun cycleDmvControlStatus(context: Context, controlId: String): List<DmvAuditControl> {
        val updated = loadDmvControls(context).map { c ->
            if (c.id == controlId) {
                val next = when (c.status) {
                    DmvControlStatus.PENDING -> DmvControlStatus.PASS
                    DmvControlStatus.PASS -> DmvControlStatus.DEFICIENT
                    DmvControlStatus.DEFICIENT -> DmvControlStatus.PENDING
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
        context.getSharedPreferences(DMV_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DMV_CONTROLS, arr.toString())
            .apply()
        return updated
    }

    // -------------------------------------------------------------------------
    // 4. Constitutional Due Process & Administrative Record-Audit Packet
    // -------------------------------------------------------------------------

    fun evaluateConstitutionalDmvReview(input: DmvConstitutionalReviewInput): DmvConstitutionalReviewPacket {
        val findings = mutableListOf<String>()
        val actions = mutableListOf<String>()
        var severeCount = 0

        if (!input.writtenNoticeProvided) {
            severeCount++
            findings.add("14th Amendment Due Process risk (Bell v. Burson): No timely written notice documented prior to adverse license/title action.")
            actions.add("Request official DMV mailing/service certificate and file written objection citing procedural due process.")
        }
        if (!input.hearingOpportunityProvided) {
            severeCount++
            findings.add("14th Amendment Due Process risk (Mackey v. Montrym): No administrative hearing opportunity documented.")
            actions.add("Submit timely written request for an administrative hearing before deadline expires.")
        }
        if (!input.stopHadReasonableSuspicionOrCheckpoint) {
            severeCount++
            findings.add("4th Amendment risk (Delaware v. Prouse): Traffic stop lacked documented reasonable articulable suspicion or neutral checkpoint criteria.")
            actions.add("Request CAD dispatch log, incident report, and dash/body camera records for counsel review.")
        }
        if (!input.dppaPermissibleUseCited) {
            findings.add("DPPA warning (18 U.S.C. § 2721): DMV record request lacks cited statutory permissible use.")
            actions.add("Identify applicable § 2721(b) permissible-use category or obtain written owner consent.")
        }

        val odometerRequired = input.vehicleModelYear >= 2011 && (input.currentYear - input.vehicleModelYear) < 20
        if (odometerRequired && !input.odometerDisclosureProvided) {
            findings.add("Federal Odometer Act warning (49 U.S.C. § 32705): MY ${input.vehicleModelYear} vehicle falls within the 20-year mandatory disclosure rule.")
            actions.add("Require signed odometer mileage statement before completing DMV title transfer.")
        }

        val status = when {
            severeCount > 0 -> "VIOLATION_FLAGGED"
            findings.isNotEmpty() -> "DUE_PROCESS_REVIEW"
            else -> "COMPLIANT"
        }
        if (findings.isEmpty()) {
            findings.add("All checked Constitutional (4th/14th Amend.), DPPA, and federal odometer prerequisites appear satisfied.")
            actions.add("Retain notice, hearing record, and title copy in permanent compliance file.")
        }

        val id = "DMV-CONST-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()
        val label = input.subjectLabel.trim().ifEmpty { "DMV Constitutional Audit" }
        val text = buildString {
            appendLine("=== ANIKA CONSTITUTIONAL DMV AUDIT PACKET ===")
            appendLine("Packet ID: $id")
            appendLine("Subject: $label")
            appendLine("Status: $status")
            appendLine("Created UTC: $ts")
            appendLine("Note: Informational audit based on U.S. Supreme Court precedent & federal statutes; not legal advice.")
            appendLine()
            appendLine("FINDINGS:")
            findings.forEach { appendLine("- $it") }
            appendLine()
            appendLine("RECOMMENDED ACTIONS:")
            actions.forEach { appendLine("- $it") }
            appendLine()
            appendLine("AUTHORITIES: Bell v. Burson (1971); Mackey v. Montrym (1979); Delaware v. Prouse (1979); Hendrick v. Maryland (1915); 18 U.S.C. § 2721; 49 U.S.C. § 32705.")
        }
        return DmvConstitutionalReviewPacket(
            id = id,
            subjectLabel = label,
            status = status,
            odometerRequired = odometerRequired,
            findings = findings,
            recommendedActions = actions,
            createdAtUtc = ts,
            packetText = text,
            sha256 = sha256Hex(text),
        )
    }

    fun loadReviewPackets(context: Context): List<DmvConstitutionalReviewPacket> {
        val raw = context.getSharedPreferences(DMV_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DMV_PACKETS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val fArr = obj.optJSONArray("findings") ?: JSONArray()
                val aArr = obj.optJSONArray("actions") ?: JSONArray()
                DmvConstitutionalReviewPacket(
                    id = obj.getString("id"),
                    subjectLabel = obj.optString("subjectLabel", ""),
                    status = obj.optString("status", "COMPLIANT"),
                    odometerRequired = obj.optBoolean("odometerRequired", false),
                    findings = (0 until fArr.length()).map { fArr.optString(it) },
                    recommendedActions = (0 until aArr.length()).map { aArr.optString(it) },
                    createdAtUtc = obj.optString("createdAtUtc", nowIso()),
                    packetText = obj.optString("packetText", ""),
                    sha256 = obj.optString("sha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveReviewPacket(
        context: Context,
        packet: DmvConstitutionalReviewPacket,
    ): List<DmvConstitutionalReviewPacket> {
        val updated = listOf(packet) + loadReviewPackets(context).take(29)
        val arr = JSONArray()
        updated.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("subjectLabel", p.subjectLabel)
                    put("status", p.status)
                    put("odometerRequired", p.odometerRequired)
                    put("findings", JSONArray(p.findings))
                    put("actions", JSONArray(p.recommendedActions))
                    put("createdAtUtc", p.createdAtUtc)
                    put("packetText", p.packetText)
                    put("sha256", p.sha256)
                },
            )
        }
        context.getSharedPreferences(DMV_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DMV_PACKETS, arr.toString())
            .apply()
        return updated
    }
}
