package com.example.ucc

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class OfficialFedChannelTab(val label: String, val tag: String) {
    TREASURY_API("Treasury API", "fedch_tab_treasury"),
    CHANNEL_ROUTER("Channel Router", "fedch_tab_router"),
    DISTRICTS_12("12 Fed Districts", "fedch_tab_districts"),
}

enum class TreasuryFiscalEndpoint(
    val id: String,
    val label: String,
    val statutoryBasis: String,
    val endpointUrl: String,
) {
    TGA_OPERATING_CASH(
        id = "TGA_OPERATING_CASH",
        label = "TGA Cash at Fed",
        statutoryBasis = "Federal Reserve Act § 15 (12 U.S.C. § 391) — Reserve Banks as U.S. fiscal agents",
        endpointUrl = "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v1/accounting/dts/operating_cash_balance?format=json&sort=-record_date&page[size]=5",
    ),
    DEBT_TO_PENNY(
        id = "DEBT_TO_PENNY",
        label = "Debt to the Penny",
        statutoryBasis = "U.S. Const. Art. I, § 8, cl. 2 — Congressional borrowing authority",
        endpointUrl = "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v2/accounting/od/debt_to_penny?format=json&sort=-record_date&page[size]=5",
    ),
}

data class TreasuryFiscalRecord(
    val date: String,
    val label: String,
    val valueText: String,
    val detail: String,
)

data class TreasuryFiscalFetchResult(
    val success: Boolean,
    val endpoint: TreasuryFiscalEndpoint,
    val httpStatusCode: Int,
    val checkedAtUtc: String,
    val records: List<TreasuryFiscalRecord> = emptyList(),
    val summary: String,
    val errorMessage: String? = null,
)

data class ProperChannelRoute(
    val id: String,
    val issueCategory: String,
    val branch: String,
    val authority: String,
    val officialOffice: String,
    val authorizedScope: String,
    val officialUrl: String,
)

data class FedDistrictBank(
    val districtNumber: Int,
    val city: String,
    val legalName: String,
    val statesCovered: List<String>,
    val statutoryNote: String,
    val officialUrl: String,
)

object TreasuryAndFedChannelsEngine {

    val properChannelRoutes: List<ProperChannelRoute> = listOf(
        ProperChannelRoute(
            id = "route_legislation",
            issueCategory = "Statutory Mandate, Reform & Monetary Policy Oversight",
            branch = "Article I — Legislative",
            authority = "U.S. Const. Art. I, § 8, cl. 5 & 12 U.S.C. § 225b",
            officialOffice = "U.S. Congress (House Financial Services & Senate Banking)",
            authorizedScope = "Enacts or amends the Federal Reserve Act, sets statutory audit scope, and holds semi-annual oversight hearings.",
            officialUrl = "https://www.banking.senate.gov",
        ),
        ProperChannelRoute(
            id = "route_gao_audit",
            issueCategory = "Operational, Financial Control & § 13(3) Facility Audits",
            branch = "Article I — Support Agency",
            authority = "31 U.S.C. § 714 (a), (e), (f)",
            officialOffice = "U.S. Government Accountability Office (GAO)",
            authorizedScope = "Audits Federal Reserve operations, controls, and Dodd-Frank emergency lending facilities (excluding § 714(b) policy deliberations).",
            officialUrl = "https://www.gao.gov/topics/banking-and-financial-markets",
        ),
        ProperChannelRoute(
            id = "route_appointments",
            issueCategory = "Board Governor Nominations & Confirmations",
            branch = "Article II + Senate",
            authority = "U.S. Const. Art. II, § 2, cl. 2 & 12 U.S.C. § 241",
            officialOffice = "President of the United States & U.S. Senate",
            authorizedScope = "Nominates and confirms the seven members of the Board of Governors, Chair, and Vice Chairs.",
            officialUrl = "https://www.senate.gov/senators/senators-contact.htm",
        ),
        ProperChannelRoute(
            id = "route_treasury_fiscal",
            issueCategory = "Fiscal Agent Account (TGA), Debt & § 13(3) Approval",
            branch = "Article II — Executive",
            authority = "12 U.S.C. §§ 343, 391 & Art. I, § 8, cl. 2",
            officialOffice = "U.S. Department of the Treasury",
            authorizedScope = "Approves emergency § 13(3) facilities, manages public debt, and oversees Treasury General Account deposits at the Fed.",
            officialUrl = "https://fiscaldata.treasury.gov",
        ),
        ProperChannelRoute(
            id = "route_rulemaking",
            issueCategory = "Federal Reserve Regulations (Reg. J, CC, Z, etc.)",
            branch = "Independent Federal Agency",
            authority = "5 U.S.C. § 553 (APA) & 12 U.S.C. § 248",
            officialOffice = "Board of Governors / Federal Register & Regulations.gov",
            authorizedScope = "Receives mandatory public comments on proposed rules before finalization in 12 CFR.",
            officialUrl = "https://www.regulations.gov",
        ),
        ProperChannelRoute(
            id = "route_foia",
            issueCategory = "Public Records & Transparency Requests",
            branch = "Statutory Public Right",
            authority = "5 U.S.C. § 552 (FOIA)",
            officialOffice = "Federal Reserve Board FOIA Office",
            authorizedScope = "Processes citizen records requests under a 20-business-day statutory determination clock.",
            officialUrl = "https://www.federalreserve.gov/foia/request.htm",
        ),
        ProperChannelRoute(
            id = "route_oig",
            issueCategory = "Fraud, Waste, Abuse or Internal Misconduct",
            branch = "Independent Watchdog",
            authority = "Inspector General Act (5 U.S.C. Ch. 4)",
            officialOffice = "Federal Reserve Board OIG Hotline",
            authorizedScope = "Investigates alleged waste, fraud, abuse, or misconduct within Board or CFPB operations.",
            officialUrl = "https://oig.federalreserve.gov/hotline.htm",
        ),
        ProperChannelRoute(
            id = "route_consumer",
            issueCategory = "Individual Bank Disputes & Consumer Protection",
            branch = "Supervision & Enforcement",
            authority = "12 U.S.C. § 5534 & Federal Consumer Laws",
            officialOffice = "Federal Reserve Consumer Help & CFPB",
            authorizedScope = "Routes documented disputes involving state member banks and consumer financial services.",
            officialUrl = "https://www.federalreserveconsumerhelp.gov",
        ),
        ProperChannelRoute(
            id = "route_judicial",
            issueCategory = "Constitutional & Administrative Law Review",
            branch = "Article III — Judicial",
            authority = "U.S. Const. Art. III & 5 U.S.C. § 702 (APA)",
            officialOffice = "U.S. District Courts & Courts of Appeals",
            authorizedScope = "Adjudicates justiciable legal disputes, FOIA enforcement suits, and APA challenges with legal standing.",
            officialUrl = "https://www.uscourts.gov/federal-court-finder/search",
        ),
    )

    val fedDistrictBanks: List<FedDistrictBank> = listOf(
        FedDistrictBank(1, "Boston", "Federal Reserve Bank of Boston", listOf("CT", "MA", "ME", "NH", "RI", "VT"), "New England district supervision & FedNow development.", "https://www.bostonfed.org"),
        FedDistrictBank(2, "New York", "Federal Reserve Bank of New York", listOf("NY", "NJ", "CT", "PR", "VI"), "Executes FOMC open market ops & holds Treasury General Account (12 U.S.C. § 391).", "https://www.newyorkfed.org"),
        FedDistrictBank(3, "Philadelphia", "Federal Reserve Bank of Philadelphia", listOf("DE", "NJ", "PA"), "Mid-Atlantic district operations & payment research.", "https://www.philadelphiafed.org"),
        FedDistrictBank(4, "Cleveland", "Federal Reserve Bank of Cleveland", listOf("KY", "OH", "PA", "WV"), "4th District bank supervision & inflation research.", "https://www.clevelandfed.org"),
        FedDistrictBank(5, "Richmond", "Federal Reserve Bank of Richmond", listOf("DC", "MD", "NC", "SC", "VA", "WV"), "5th District banking supervision & treasury services.", "https://www.richmondfed.org"),
        FedDistrictBank(6, "Atlanta", "Federal Reserve Bank of Atlanta", listOf("AL", "FL", "GA", "LA", "MS", "TN"), "6th District operations & retail payments office.", "https://www.frbatlanta.org"),
        FedDistrictBank(7, "Chicago", "Federal Reserve Bank of Chicago", listOf("IA", "IL", "IN", "MI", "WI"), "7th District supervision & financial markets group.", "https://www.chicagofed.org"),
        FedDistrictBank(8, "St. Louis", "Federal Reserve Bank of St. Louis", listOf("AR", "IL", "IN", "KY", "MO", "MS", "TN"), "Operates FRED public economic & H.4.1 data repository.", "https://www.stlouisfed.org"),
        FedDistrictBank(9, "Minneapolis", "Federal Reserve Bank of Minneapolis", listOf("MI", "MN", "MT", "ND", "SD", "WI"), "9th District supervision & regional economic research.", "https://www.minneapolisfed.org"),
        FedDistrictBank(10, "Kansas City", "Federal Reserve Bank of Kansas City", listOf("CO", "KS", "MO", "NE", "NM", "OK", "WY"), "10th District supervision & Jackson Hole symposium.", "https://www.kansascityfed.org"),
        FedDistrictBank(11, "Dallas", "Federal Reserve Bank of Dallas", listOf("LA", "NM", "TX"), "11th District energy/border economy & supervision.", "https://www.dallasfed.org"),
        FedDistrictBank(12, "San Francisco", "Federal Reserve Bank of San Francisco", listOf("AK", "AZ", "CA", "HI", "ID", "NV", "OR", "UT", "WA"), "Largest geographic district covering West Coast & Pacific.", "https://www.frbsf.org"),
    )

    fun findDistrictsForState(stateCode: String): List<FedDistrictBank> {
        val code = stateCode.trim().uppercase(Locale.US)
        if (code.isBlank()) return fedDistrictBanks
        return fedDistrictBanks.filter { code in it.statesCovered }
    }

    suspend fun fetchTreasuryFiscalData(
        endpoint: TreasuryFiscalEndpoint,
        transport: UccHttpTransport = OkHttpUccHttpTransport(),
    ): TreasuryFiscalFetchResult {
        val timestamp = nowUtcIso()
        val response = try {
            transport.get(
                url = endpoint.endpointUrl,
                headers = mapOf("Accept" to "application/json"),
            )
        } catch (t: Throwable) {
            return TreasuryFiscalFetchResult(
                success = false,
                endpoint = endpoint,
                httpStatusCode = 0,
                checkedAtUtc = timestamp,
                summary = "Network error querying U.S. Treasury Fiscal Data API.",
                errorMessage = t.message ?: t::class.java.simpleName,
            )
        }

        if (response.statusCode !in 200..299) {
            return TreasuryFiscalFetchResult(
                success = false,
                endpoint = endpoint,
                httpStatusCode = response.statusCode,
                checkedAtUtc = timestamp,
                summary = "HTTP ${response.statusCode} from U.S. Treasury Fiscal Data API.",
                errorMessage = response.body.take(160).replace("\n", " ").ifBlank { "No body returned" },
            )
        }

        return try {
            val records = when (endpoint) {
                TreasuryFiscalEndpoint.TGA_OPERATING_CASH -> parseOperatingCashBalance(response.body)
                TreasuryFiscalEndpoint.DEBT_TO_PENNY -> parseDebtToPenny(response.body)
            }
            TreasuryFiscalFetchResult(
                success = true,
                endpoint = endpoint,
                httpStatusCode = response.statusCode,
                checkedAtUtc = timestamp,
                records = records,
                summary = "Live HTTP ${response.statusCode} · ${records.size} official Treasury record(s) returned.",
            )
        } catch (t: Throwable) {
            TreasuryFiscalFetchResult(
                success = false,
                endpoint = endpoint,
                httpStatusCode = response.statusCode,
                checkedAtUtc = timestamp,
                summary = "Parse error reading Treasury Fiscal Data JSON.",
                errorMessage = t.message ?: "Unexpected JSON payload",
            )
        }
    }

    private fun parseOperatingCashBalance(body: String): List<TreasuryFiscalRecord> {
        val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
        return (0 until data.length()).mapNotNull { idx ->
            val obj = data.optJSONObject(idx) ?: return@mapNotNull null
            val date = obj.optString("record_date", "")
            val accountType = obj.optString("account_type", "Treasury Operating Account")
            val closeToday = obj.optString("close_today_bal", "").takeUnless { it == "null" }.orEmpty()
            val openToday = obj.optString("open_today_bal", "").takeUnless { it == "null" }.orEmpty()
            val displayVal = when {
                closeToday.isNotBlank() -> "$${closeToday}M"
                openToday.isNotBlank() -> "$${openToday}M (Open)"
                else -> "N/A"
            }
            TreasuryFiscalRecord(
                date = date,
                label = accountType,
                valueText = displayVal,
                detail = "Daily Treasury Statement · Open: ${if (openToday.isNotBlank()) "$$openToday M" else "N/A"}",
            )
        }
    }

    private fun parseDebtToPenny(body: String): List<TreasuryFiscalRecord> {
        val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
        return (0 until data.length()).mapNotNull { idx ->
            val obj = data.optJSONObject(idx) ?: return@mapNotNull null
            val date = obj.optString("record_date", "")
            val totalDebt = obj.optString("tot_pub_debt_out_amt", "0")
            val publicDebt = obj.optString("debt_held_public_amt", "0")
            val intraGov = obj.optString("intragov_hold_amt", "0")
            TreasuryFiscalRecord(
                date = date,
                label = "Total Public Debt Outstanding",
                valueText = formatBigDollars(totalDebt),
                detail = "Public: ${formatBigDollars(publicDebt)} · Intragov: ${formatBigDollars(intraGov)}",
            )
        }
    }

    private fun formatBigDollars(raw: String): String {
        val num = raw.toDoubleOrNull() ?: return "$$raw"
        return when {
            num >= 1_000_000_000_000.0 -> String.format(Locale.US, "$%.2fT", num / 1_000_000_000_000.0)
            num >= 1_000_000_000.0 -> String.format(Locale.US, "$%.2fB", num / 1_000_000_000.0)
            else -> String.format(Locale.US, "$%,.2f", num)
        }
    }

    private fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}
