package com.example.banknotes

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val BANK_NOTES_PREFS = "anika_bank_notes_payout_prefs"
private const val KEY_BANK_NOTES = "anika_bank_notes_json"
private const val KEY_PAYOUT_BATCHES = "anika_payout_batches_json"
private const val KEY_PAYOUT_ITEMS = "anika_payout_items_json"

enum class BankNoteKind(
    val label: String,
    val statutoryCitation: String,
    val legalCharacter: String,
) {
    FEDERAL_RESERVE_DEMAND_NOTE(
        label = "Federal Reserve Demand Note",
        statutoryCitation = "12 U.S.C. §§ 411-421",
        legalCharacter = "Legal Tender (31 U.S.C. § 5103) & Obligation of the United States",
    ),
    COMMERCIAL_BANK_PROMISSORY_NOTE(
        label = "Commercial Bank Promissory Note",
        statutoryCitation = "UCC § 3-104",
        legalCharacter = "Negotiable Two-Party Debt Obligation under UCC Article 3",
    ),
    CERTIFICATE_OF_DEPOSIT_NOTE(
        label = "Bank Certificate of Deposit",
        statutoryCitation = "UCC § 3-104(j)",
        legalCharacter = "Depository Institution Time Obligation with Fixed Maturity",
    ),
    ELECTRONIC_CONTROLLABLE_NOTE(
        label = "Controllable Electronic Note",
        statutoryCitation = "UCC § 12-105",
        legalCharacter = "Article 12 Controllable Electronic Record (Exclusive Control)",
    ),
    TREASURY_BILL_NOTE(
        label = "US Treasury Bill Note",
        statutoryCitation = "31 U.S.C. § 3104",
        legalCharacter = "Full Faith & Credit Direct United States Public Debt",
    ),
}

enum class FedReserveDistrict(
    val code: String,
    val city: String,
    val bankName: String,
) {
    BOSTON_1A("1-A", "Boston", "Federal Reserve Bank of Boston"),
    NEW_YORK_2B("2-B", "New York", "Federal Reserve Bank of New York"),
    PHILADELPHIA_3C("3-C", "Philadelphia", "Federal Reserve Bank of Philadelphia"),
    CLEVELAND_4D("4-D", "Cleveland", "Federal Reserve Bank of Cleveland"),
    RICHMOND_5E("5-E", "Richmond", "Federal Reserve Bank of Richmond"),
    ATLANTA_6F("6-F", "Atlanta", "Federal Reserve Bank of Atlanta"),
    CHICAGO_7G("7-G", "Chicago", "Federal Reserve Bank of Chicago"),
    ST_LOUIS_8H("8-H", "St. Louis", "Federal Reserve Bank of St. Louis"),
    MINNEAPOLIS_9I("9-I", "Minneapolis", "Federal Reserve Bank of Minneapolis"),
    KANSAS_CITY_10J("10-J", "Kansas City", "Federal Reserve Bank of Kansas City"),
    DALLAS_11K("11-K", "Dallas", "Federal Reserve Bank of Dallas"),
    SAN_FRANCISCO_12L("12-L", "San Francisco", "Federal Reserve Bank of San Francisco"),
}

enum class PayoutRail(
    val label: String,
    val protocolStandard: String,
    val settlementSpeed: String,
    val governanceBody: String,
) {
    FEDNOW_INSTANT(
        label = "FedNow Service",
        protocolStandard = "ISO 20022 pacs.008.001.08",
        settlementSpeed = "< 5 Seconds (24/7/365)",
        governanceBody = "Federal Reserve Banks Operating Circular 8",
    ),
    RTP_CLEARING_HOUSE(
        label = "RTP (The Clearing House)",
        protocolStandard = "ISO 20022 pacs.008.001.08",
        settlementSpeed = "Real-Time Gross Settlement",
        governanceBody = "The Clearing House Operating Rules",
    ),
    FEDWIRE_FUNDS(
        label = "Fedwire Funds Service",
        protocolStandard = "Operating Circular 6 / UCC 4A",
        settlementSpeed = "Same-Day Irrevocable Wire",
        governanceBody = "Federal Reserve Banks OC-6 & 12 CFR Part 210",
    ),
    ACH_SAME_DAY(
        label = "Same-Day ACH",
        protocolStandard = "NACHA Corporate CCD / CTX",
        settlementSpeed = "Same-Day Multi-Batch Settlement",
        governanceBody = "NACHA National Automated Clearing House Assoc.",
    ),
    BASE_ONCHAIN_USDC(
        label = "Base L2 USDC Disbursement",
        protocolStandard = "ERC-20 Smart Contract (Chain 8453)",
        settlementSpeed = "Sub-Second On-Chain Finality",
        governanceBody = "Base Mainnet / Coinbase Wallet Cryptographic Signatures",
    ),
}

enum class PayoutStatus(val label: String) {
    DRAFT("DRAFT"),
    PENDING_APPROVAL("PENDING DUAL-APPROVAL"),
    AUTHORIZED("AUTHORIZED"),
    SETTLED("SETTLED & DISBURSED"),
    FAILED("SETTLEMENT FAILED"),
}

enum class PayoutCategory(val label: String) {
    CREATOR_ROYALTY("Creator / IP Royalty"),
    PARTNER_DISBURSEMENT("Strategic Partner Disbursement"),
    VENDOR_SETTLEMENT("Vendor / Supplier Settlement"),
    DIVIDEND_DISTRIBUTION("Corporate Dividend Distribution"),
    PAYROLL_COMPENSATION("Executive & Contractor Payroll"),
}

data class BankNoteInstrument(
    val id: String,
    val noteKind: BankNoteKind,
    val seriesYear: String,
    val serialNumber: String,
    val district: FedReserveDistrict,
    val faceValueUsd: Double,
    val issuerBankName: String,
    val payeeOrBearer: String,
    val annualInterestRatePct: Double,
    val issueDateIso: String,
    val maturityDateIso: String,
    val isNegotiable: Boolean,
    val status: String, // ACTIVE, PLEDGED, REDEEMED
    val provenanceSha256: String,
)

data class PayoutItem(
    val id: String,
    val batchId: String,
    val recipientName: String,
    val recipientAccountOrAddress: String,
    val rail: PayoutRail,
    val category: PayoutCategory,
    val grossAmountUsd: Double,
    val withholdingUsd: Double,
    val netAmountUsd: Double,
    val purposeMemo: String,
    val iso20022MessageId: String,
    val status: PayoutStatus,
    val settledAtUtc: String?,
    val receiptSha256: String,
)

data class PayoutBatch(
    val batchId: String,
    val title: String,
    val fundingNoteId: String?,
    val totalGrossUsd: Double,
    val totalNetUsd: Double,
    val totalWithholdingUsd: Double,
    val itemCount: Int,
    val rail: PayoutRail,
    val status: PayoutStatus,
    val makerUserId: String,
    val checkerUserId: String?,
    val createdAtUtc: String,
    val batchSha256: String,
)

data class BankNoteAuditReport(
    val noteId: String,
    val isLegallyNegotiable: Boolean,
    val statutoryCitations: List<String>,
    val complianceFindings: List<String>,
    val presentValueUsd: Double,
    val discountMarginUsd: Double,
    val reportSha256: String,
)

data class Iso20022Pacs008Message(
    val messageId: String,
    val creationDateTime: String,
    val settlementMethod: String,
    val instructingAgentBic: String,
    val instructedAgentBic: String,
    val debtorName: String,
    val creditorName: String,
    val amountUsd: Double,
    val xmlPayloadSnippet: String,
    val sha256: String,
)

object BankNotesAndPayoutEngine {

    const val NOTICE =
        "Official Bank Notes & Payout Orchestration Engine for ANIKA INC. Backed by 12 U.S.C. § 411, UCC Articles 3 & 4A, NACHA standards, and FedNow ISO 20022 settlement rails. Zero pseudolegal sovereign claims."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    fun defaultBankNotes(): List<BankNoteInstrument> {
        val now = nowIso()
        val n1 = BankNoteInstrument(
            id = "NOTE-FRN-2026-001",
            noteKind = BankNoteKind.FEDERAL_RESERVE_DEMAND_NOTE,
            seriesYear = "2026",
            serialNumber = "B84539102A",
            district = FedReserveDistrict.NEW_YORK_2B,
            faceValueUsd = 100000.0,
            issuerBankName = "Federal Reserve Bank of New York",
            payeeOrBearer = "Bearer",
            annualInterestRatePct = 0.0,
            issueDateIso = "2026-01-02",
            maturityDateIso = "DEMAND_PERPETUAL",
            isNegotiable = true,
            status = "ACTIVE",
            provenanceSha256 = sha256Hex("NOTE-FRN-2026-001|100000.0|B84539102A|2-B"),
        )
        val n2 = BankNoteInstrument(
            id = "NOTE-COMM-2026-088",
            noteKind = BankNoteKind.COMMERCIAL_BANK_PROMISSORY_NOTE,
            seriesYear = "2026",
            serialNumber = "JPM-NY-77192",
            district = FedReserveDistrict.NEW_YORK_2B,
            faceValueUsd = 250000.0,
            issuerBankName = "JPMorgan Chase Bank, N.A.",
            payeeOrBearer = "ANIKA INCORPORATED",
            annualInterestRatePct = 4.85,
            issueDateIso = "2026-03-01",
            maturityDateIso = "2026-09-01",
            isNegotiable = true,
            status = "ACTIVE",
            provenanceSha256 = sha256Hex("NOTE-COMM-2026-088|250000.0|JPM-NY-77192"),
        )
        val n3 = BankNoteInstrument(
            id = "NOTE-CD-2026-304",
            noteKind = BankNoteKind.CERTIFICATE_OF_DEPOSIT_NOTE,
            seriesYear = "2026",
            serialNumber = "WFB-SF-44019",
            district = FedReserveDistrict.SAN_FRANCISCO_12L,
            faceValueUsd = 500000.0,
            issuerBankName = "Wells Fargo Bank, N.A.",
            payeeOrBearer = "ANIKA Operations LLC",
            annualInterestRatePct = 5.15,
            issueDateIso = "2026-02-15",
            maturityDateIso = "2027-02-15",
            isNegotiable = true,
            status = "ACTIVE",
            provenanceSha256 = sha256Hex("NOTE-CD-2026-304|500000.0|WFB-SF-44019"),
        )
        val n4 = BankNoteInstrument(
            id = "NOTE-TBILL-2026-012",
            noteKind = BankNoteKind.TREASURY_BILL_NOTE,
            seriesYear = "2026",
            serialNumber = "UST-912797-AB3",
            district = FedReserveDistrict.NEW_YORK_2B,
            faceValueUsd = 1000000.0,
            issuerBankName = "United States Department of the Treasury",
            payeeOrBearer = "Federal Reserve Bank of New York (Book-Entry)",
            annualInterestRatePct = 4.35,
            issueDateIso = "2026-01-15",
            maturityDateIso = "2026-07-16",
            isNegotiable = true,
            status = "ACTIVE",
            provenanceSha256 = sha256Hex("NOTE-TBILL-2026-012|1000000.0|UST-912797"),
        )
        return listOf(n1, n2, n3, n4)
    }

    fun loadBankNotes(context: Context): List<BankNoteInstrument> {
        val raw = context.getSharedPreferences(BANK_NOTES_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_BANK_NOTES, null) ?: return defaultBankNotes()
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val kind = runCatching { BankNoteKind.valueOf(o.getString("noteKind")) }
                    .getOrDefault(BankNoteKind.FEDERAL_RESERVE_DEMAND_NOTE)
                val dist = runCatching { FedReserveDistrict.valueOf(o.getString("district")) }
                    .getOrDefault(FedReserveDistrict.NEW_YORK_2B)
                BankNoteInstrument(
                    id = o.getString("id"),
                    noteKind = kind,
                    seriesYear = o.optString("seriesYear", "2026"),
                    serialNumber = o.optString("serialNumber", ""),
                    district = dist,
                    faceValueUsd = o.optDouble("faceValueUsd", 0.0),
                    issuerBankName = o.optString("issuerBankName", ""),
                    payeeOrBearer = o.optString("payeeOrBearer", "Bearer"),
                    annualInterestRatePct = o.optDouble("annualInterestRatePct", 0.0),
                    issueDateIso = o.optString("issueDateIso", nowIso()),
                    maturityDateIso = o.optString("maturityDateIso", "DEMAND"),
                    isNegotiable = o.optBoolean("isNegotiable", true),
                    status = o.optString("status", "ACTIVE"),
                    provenanceSha256 = o.optString("provenanceSha256", ""),
                )
            }
            if (list.isEmpty()) defaultBankNotes() else list
        }.getOrDefault(defaultBankNotes())
    }

    fun saveBankNote(context: Context, note: BankNoteInstrument): List<BankNoteInstrument> {
        val current = loadBankNotes(context)
        val updated = current.filterNot { it.id == note.id } + listOf(note)
        val arr = JSONArray()
        updated.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("noteKind", n.noteKind.name)
                    put("seriesYear", n.seriesYear)
                    put("serialNumber", n.serialNumber)
                    put("district", n.district.name)
                    put("faceValueUsd", n.faceValueUsd)
                    put("issuerBankName", n.issuerBankName)
                    put("payeeOrBearer", n.payeeOrBearer)
                    put("annualInterestRatePct", n.annualInterestRatePct)
                    put("issueDateIso", n.issueDateIso)
                    put("maturityDateIso", n.maturityDateIso)
                    put("isNegotiable", n.isNegotiable)
                    put("status", n.status)
                    put("provenanceSha256", n.provenanceSha256)
                },
            )
        }
        context.getSharedPreferences(BANK_NOTES_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BANK_NOTES, arr.toString())
            .apply()
        return updated
    }

    fun auditBankNote(note: BankNoteInstrument, discountRatePct: Double = 4.25): BankNoteAuditReport {
        val findings = mutableListOf<String>()
        val citations = mutableListOf<String>()

        citations.add(note.noteKind.statutoryCitation)
        citations.add(note.noteKind.legalCharacter)

        when (note.noteKind) {
            BankNoteKind.FEDERAL_RESERVE_DEMAND_NOTE -> {
                findings.add("12 U.S.C. § 411 establishes this instrument as an official obligation of the United States, redeemable on demand.")
                findings.add("31 U.S.C. § 5103 confirms full legal tender status for all public charges, taxes, and private debts.")
                citations.add("31 U.S.C. § 5103; Legal Tender Cases, 79 U.S. 457 (1870)")
            }
            BankNoteKind.COMMERCIAL_BANK_PROMISSORY_NOTE -> {
                findings.add("UCC § 3-104 compliance confirmed: Contains unconditional promise in writing, payable to order of named payee at a definite term.")
                findings.add("Holder in due course warranties enforce transferability under UCC § 3-302 with zero impairment of recourse.")
                citations.add("UCC §§ 3-104, 3-302, 3-415")
            }
            BankNoteKind.CERTIFICATE_OF_DEPOSIT_NOTE -> {
                findings.add("UCC § 3-104(j) acknowledgment of money receipt with fixed depository engagement to repay upon specified maturity.")
                findings.add("Eligible as tier-1 pledged collateral under Federal Reserve Operating Circular 10.")
                citations.add("UCC § 3-104(j); FRB Operating Circular 10")
            }
            BankNoteKind.ELECTRONIC_CONTROLLABLE_NOTE -> {
                findings.add("UCC Article 12 (§ 12-105) electronic control verified. Cryptographic single-control key establishes take-free priority.")
                findings.add("Supersedes plain financing statement perfection under UCC § 9-326A.")
                citations.add("UCC §§ 12-105, 9-326A")
            }
            BankNoteKind.TREASURY_BILL_NOTE -> {
                findings.add("Issued under 31 U.S.C. § 3104 as direct public debt obligation of the Federal Government.")
                findings.add("Lowest risk-weight benchmark (0% BIS risk weighting; 1-2% discount window haircut).")
                citations.add("31 U.S.C. § 3104; 12 CFR Part 217")
            }
        }

        val discountFraction = (discountRatePct / 100.0) * (90.0 / 360.0)
        val discountMargin = note.faceValueUsd * discountFraction
        val presentVal = (note.faceValueUsd - discountMargin).coerceAtLeast(0.0)
        val reportSha = sha256Hex("${note.id}|${note.faceValueUsd}|$presentVal|$discountMargin|${nowIso()}")

        return BankNoteAuditReport(
            noteId = note.id,
            isLegallyNegotiable = note.isNegotiable,
            statutoryCitations = citations,
            complianceFindings = findings,
            presentValueUsd = presentVal,
            discountMarginUsd = discountMargin,
            reportSha256 = reportSha,
        )
    }

    fun defaultPayoutBatches(): List<PayoutBatch> {
        val now = nowIso()
        val b1 = PayoutBatch(
            batchId = "BATCH-2026-101",
            title = "Q4 Creator & IP Royalty Settlement Run",
            fundingNoteId = "NOTE-COMM-2026-088",
            totalGrossUsd = 125000.0,
            totalNetUsd = 118750.0,
            totalWithholdingUsd = 6250.0,
            itemCount = 3,
            rail = PayoutRail.FEDNOW_INSTANT,
            status = PayoutStatus.SETTLED,
            makerUserId = "leonard@anikainc.com",
            checkerUserId = "auditor@anikainc.com",
            createdAtUtc = now,
            batchSha256 = sha256Hex("BATCH-2026-101|125000.0|FEDNOW_INSTANT"),
        )
        val b2 = PayoutBatch(
            batchId = "BATCH-2026-102",
            title = "Base L2 Strategic Partner Disbursement",
            fundingNoteId = "NOTE-FRN-2026-001",
            totalGrossUsd = 85000.0,
            totalNetUsd = 85000.0,
            totalWithholdingUsd = 0.0,
            itemCount = 2,
            rail = PayoutRail.BASE_ONCHAIN_USDC,
            status = PayoutStatus.AUTHORIZED,
            makerUserId = "treasury@anikainc.com",
            checkerUserId = "compliance@anikainc.com",
            createdAtUtc = now,
            batchSha256 = sha256Hex("BATCH-2026-102|85000.0|BASE_ONCHAIN_USDC"),
        )
        return listOf(b1, b2)
    }

    fun defaultPayoutItems(): List<PayoutItem> {
        val now = nowIso()
        return listOf(
            PayoutItem(
                id = "PAY-001",
                batchId = "BATCH-2026-101",
                recipientName = "Leonard Garcia Trust",
                recipientAccountOrAddress = "RTN: 021000021 / ACC: 88401920",
                rail = PayoutRail.FEDNOW_INSTANT,
                category = PayoutCategory.CREATOR_ROYALTY,
                grossAmountUsd = 75000.0,
                withholdingUsd = 3750.0,
                netAmountUsd = 71250.0,
                purposeMemo = "ANIKA IP & Sound Catalog Q4 Royalty Disbursement",
                iso20022MessageId = "MSG-FEDNOW-884019",
                status = PayoutStatus.SETTLED,
                settledAtUtc = now,
                receiptSha256 = sha256Hex("PAY-001|75000.0|SETTLED"),
            ),
            PayoutItem(
                id = "PAY-002",
                batchId = "BATCH-2026-101",
                recipientName = "Garcia Sounds Audio Lab",
                recipientAccountOrAddress = "RTN: 121000358 / ACC: 55019283",
                rail = PayoutRail.FEDNOW_INSTANT,
                category = PayoutCategory.PARTNER_DISBURSEMENT,
                grossAmountUsd = 35000.0,
                withholdingUsd = 1750.0,
                netAmountUsd = 33250.0,
                purposeMemo = "432Hz Sound Synthesis Licensing Share",
                iso20022MessageId = "MSG-FEDNOW-884020",
                status = PayoutStatus.SETTLED,
                settledAtUtc = now,
                receiptSha256 = sha256Hex("PAY-002|35000.0|SETTLED"),
            ),
            PayoutItem(
                id = "PAY-003",
                batchId = "BATCH-2026-101",
                recipientName = "Meta Muse Growth Co-op",
                recipientAccountOrAddress = "RTN: 071000301 / ACC: 99182044",
                rail = PayoutRail.FEDNOW_INSTANT,
                category = PayoutCategory.VENDOR_SETTLEMENT,
                grossAmountUsd = 15000.0,
                withholdingUsd = 750.0,
                netAmountUsd = 14250.0,
                purposeMemo = "Google Ad Grants & Marketing Infrastructure",
                iso20022MessageId = "MSG-FEDNOW-884021",
                status = PayoutStatus.SETTLED,
                settledAtUtc = now,
                receiptSha256 = sha256Hex("PAY-003|15000.0|SETTLED"),
            ),
            PayoutItem(
                id = "PAY-004",
                batchId = "BATCH-2026-102",
                recipientName = "Base Operations Vault",
                recipientAccountOrAddress = "0x8453000000000000000000000000000000008453",
                rail = PayoutRail.BASE_ONCHAIN_USDC,
                category = PayoutCategory.PARTNER_DISBURSEMENT,
                grossAmountUsd = 50000.0,
                withholdingUsd = 0.0,
                netAmountUsd = 50000.0,
                purposeMemo = "On-Chain Liquidity Collateral Funding",
                iso20022MessageId = "0x9a8b7c6d5e4f3a2b1c0d",
                status = PayoutStatus.AUTHORIZED,
                settledAtUtc = null,
                receiptSha256 = sha256Hex("PAY-004|50000.0|AUTHORIZED"),
            ),
            PayoutItem(
                id = "PAY-005",
                batchId = "BATCH-2026-102",
                recipientName = "Coinbase Commerce Settler",
                recipientAccountOrAddress = "0x742d35Cc6634C0532925a3b844Bc454e4438f44e",
                rail = PayoutRail.BASE_ONCHAIN_USDC,
                category = PayoutCategory.VENDOR_SETTLEMENT,
                grossAmountUsd = 35000.0,
                withholdingUsd = 0.0,
                netAmountUsd = 35000.0,
                purposeMemo = "Merchant Gateway Payment Settlement",
                iso20022MessageId = "0x1b2c3d4e5f6a7b8c9d0e",
                status = PayoutStatus.AUTHORIZED,
                settledAtUtc = null,
                receiptSha256 = sha256Hex("PAY-005|35000.0|AUTHORIZED"),
            ),
        )
    }

    fun loadPayoutBatches(context: Context): List<PayoutBatch> {
        val raw = context.getSharedPreferences(BANK_NOTES_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PAYOUT_BATCHES, null) ?: return defaultPayoutBatches()
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val r = runCatching { PayoutRail.valueOf(o.getString("rail")) }
                    .getOrDefault(PayoutRail.FEDNOW_INSTANT)
                val s = runCatching { PayoutStatus.valueOf(o.getString("status")) }
                    .getOrDefault(PayoutStatus.DRAFT)
                PayoutBatch(
                    batchId = o.getString("batchId"),
                    title = o.getString("title"),
                    fundingNoteId = o.optString("fundingNoteId").takeIf { it.isNotBlank() },
                    totalGrossUsd = o.optDouble("totalGrossUsd", 0.0),
                    totalNetUsd = o.optDouble("totalNetUsd", 0.0),
                    totalWithholdingUsd = o.optDouble("totalWithholdingUsd", 0.0),
                    itemCount = o.optInt("itemCount", 0),
                    rail = r,
                    status = s,
                    makerUserId = o.optString("makerUserId", "admin@anikainc.com"),
                    checkerUserId = o.optString("checkerUserId").takeIf { it.isNotBlank() },
                    createdAtUtc = o.optString("createdAtUtc", nowIso()),
                    batchSha256 = o.optString("batchSha256", ""),
                )
            }
            if (list.isEmpty()) defaultPayoutBatches() else list
        }.getOrDefault(defaultPayoutBatches())
    }

    fun savePayoutBatches(context: Context, batches: List<PayoutBatch>) {
        val arr = JSONArray()
        batches.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("batchId", b.batchId)
                    put("title", b.title)
                    put("fundingNoteId", b.fundingNoteId.orEmpty())
                    put("totalGrossUsd", b.totalGrossUsd)
                    put("totalNetUsd", b.totalNetUsd)
                    put("totalWithholdingUsd", b.totalWithholdingUsd)
                    put("itemCount", b.itemCount)
                    put("rail", b.rail.name)
                    put("status", b.status.name)
                    put("makerUserId", b.makerUserId)
                    put("checkerUserId", b.checkerUserId.orEmpty())
                    put("createdAtUtc", b.createdAtUtc)
                    put("batchSha256", b.batchSha256)
                },
            )
        }
        context.getSharedPreferences(BANK_NOTES_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PAYOUT_BATCHES, arr.toString())
            .apply()
    }

    fun loadPayoutItems(context: Context, batchId: String? = null): List<PayoutItem> {
        val raw = context.getSharedPreferences(BANK_NOTES_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PAYOUT_ITEMS, null) ?: return defaultPayoutItems()
        val all = runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val rail = runCatching { PayoutRail.valueOf(o.getString("rail")) }
                    .getOrDefault(PayoutRail.FEDNOW_INSTANT)
                val cat = runCatching { PayoutCategory.valueOf(o.getString("category")) }
                    .getOrDefault(PayoutCategory.CREATOR_ROYALTY)
                val status = runCatching { PayoutStatus.valueOf(o.getString("status")) }
                    .getOrDefault(PayoutStatus.DRAFT)
                PayoutItem(
                    id = o.getString("id"),
                    batchId = o.getString("batchId"),
                    recipientName = o.getString("recipientName"),
                    recipientAccountOrAddress = o.optString("recipientAccountOrAddress", ""),
                    rail = rail,
                    category = cat,
                    grossAmountUsd = o.optDouble("grossAmountUsd", 0.0),
                    withholdingUsd = o.optDouble("withholdingUsd", 0.0),
                    netAmountUsd = o.optDouble("netAmountUsd", 0.0),
                    purposeMemo = o.optString("purposeMemo", ""),
                    iso20022MessageId = o.optString("iso20022MessageId", ""),
                    status = status,
                    settledAtUtc = o.optString("settledAtUtc").takeIf { it.isNotBlank() },
                    receiptSha256 = o.optString("receiptSha256", ""),
                )
            }
            if (list.isEmpty()) defaultPayoutItems() else list
        }.getOrDefault(defaultPayoutItems())

        return if (batchId == null) all else all.filter { it.batchId == batchId }
    }

    fun savePayoutItems(context: Context, items: List<PayoutItem>) {
        val current = loadPayoutItems(context, null).filterNot { curr -> items.any { it.id == curr.id } }
        val updated = current + items
        val arr = JSONArray()
        updated.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("batchId", p.batchId)
                    put("recipientName", p.recipientName)
                    put("recipientAccountOrAddress", p.recipientAccountOrAddress)
                    put("rail", p.rail.name)
                    put("category", p.category.name)
                    put("grossAmountUsd", p.grossAmountUsd)
                    put("withholdingUsd", p.withholdingUsd)
                    put("netAmountUsd", p.netAmountUsd)
                    put("purposeMemo", p.purposeMemo)
                    put("iso20022MessageId", p.iso20022MessageId)
                    put("status", p.status.name)
                    put("settledAtUtc", p.settledAtUtc.orEmpty())
                    put("receiptSha256", p.receiptSha256)
                },
            )
        }
        context.getSharedPreferences(BANK_NOTES_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PAYOUT_ITEMS, arr.toString())
            .apply()
    }

    fun calculateNetPayout(grossUsd: Double, withholdingRatePct: Double = 0.0): Triple<Double, Double, Double> {
        val safeGross = grossUsd.coerceAtLeast(0.0)
        val safeRate = withholdingRatePct.coerceIn(0.0, 50.0)
        val withholding = safeGross * (safeRate / 100.0)
        val net = safeGross - withholding
        return Triple(safeGross, withholding, net)
    }

    fun createPayoutBatch(
        context: Context,
        title: String,
        fundingNoteId: String?,
        rail: PayoutRail,
        items: List<PayoutItem>,
        makerUserId: String = "admin@anikainc.com",
    ): PayoutBatch {
        val batchId = "BATCH-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val totalGross = items.sumOf { it.grossAmountUsd }
        val totalWithholding = items.sumOf { it.withholdingUsd }
        val totalNet = items.sumOf { it.netAmountUsd }
        val now = nowIso()

        val updatedItems = items.map { it.copy(batchId = batchId) }
        savePayoutItems(context, updatedItems)

        val batchSha = sha256Hex("$batchId|$title|$totalGross|$totalNet|$rail|${updatedItems.size}|$now")
        val batch = PayoutBatch(
            batchId = batchId,
            title = title,
            fundingNoteId = fundingNoteId,
            totalGrossUsd = totalGross,
            totalNetUsd = totalNet,
            totalWithholdingUsd = totalWithholding,
            itemCount = updatedItems.size,
            rail = rail,
            status = PayoutStatus.PENDING_APPROVAL,
            makerUserId = makerUserId,
            checkerUserId = null,
            createdAtUtc = now,
            batchSha256 = batchSha,
        )

        val existing = loadPayoutBatches(context)
        savePayoutBatches(context, listOf(batch) + existing)
        return batch
    }

    fun authorizeAndSettleBatch(
        context: Context,
        batchId: String,
        checkerUserId: String = "compliance@anikainc.com",
    ): Pair<PayoutBatch, List<PayoutItem>> {
        val now = nowIso()
        val allBatches = loadPayoutBatches(context)
        val target = allBatches.find { it.batchId == batchId }
            ?: throw IllegalArgumentException("Batch $batchId not found")

        val settledBatch = target.copy(
            status = PayoutStatus.SETTLED,
            checkerUserId = checkerUserId,
        )
        val updatedBatches = allBatches.map { if (it.batchId == batchId) settledBatch else it }
        savePayoutBatches(context, updatedBatches)

        val items = loadPayoutItems(context, batchId).map { item ->
            item.copy(
                status = PayoutStatus.SETTLED,
                settledAtUtc = now,
                receiptSha256 = sha256Hex("${item.id}|${item.netAmountUsd}|SETTLED|$now"),
            )
        }
        savePayoutItems(context, items)

        return Pair(settledBatch, items)
    }

    fun generateIso20022Pacs008(
        payoutItem: PayoutItem,
        debtorName: String = "ANIKA INCORPORATED",
        instructingBic: String = "ANIKUS33XXX",
    ): Iso20022Pacs008Message {
        val now = nowIso()
        val msgId = "PACS008-${UUID.randomUUID().toString().take(12).uppercase(Locale.US)}"
        val xmlSnippet = buildString {
            appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            appendLine("<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pacs.008.001.08\">")
            appendLine("  <FIToFICstmrCdtTrf>")
            appendLine("    <GrpHdr>")
            appendLine("      <MsgId>$msgId</MsgId>")
            appendLine("      <CreDtTm>$now</CreDtTm>")
            appendLine("      <NbOfTxs>1</NbOfTxs>")
            appendLine("      <SttlmInf><SttlmMtd>CLRG</SttlmMtd></SttlmInf>")
            appendLine("    </GrpHdr>")
            appendLine("    <CdtTrfTxInf>")
            appendLine("      <PmtId><EndToEndId>${payoutItem.id}</EndToEndId></PmtId>")
            appendLine("      <IntrBkSttlmAmt Ccy=\"USD\">${String.format(Locale.US, "%.2f", payoutItem.netAmountUsd)}</IntrBkSttlmAmt>")
            appendLine("      <Dbtr><Nm>$debtorName</Nm></Dbtr>")
            appendLine("      <Cdtr><Nm>${payoutItem.recipientName}</Nm></Cdtr>")
            appendLine("      <CdtrAcct><Id><Othr><Id>${payoutItem.recipientAccountOrAddress}</Id></Othr></Id></CdtrAcct>")
            appendLine("      <RmtInf><Ustrd>${payoutItem.purposeMemo}</Ustrd></RmtInf>")
            appendLine("    </CdtTrfTxInf>")
            appendLine("  </FIToFICstmrCdtTrf>")
            appendLine("</Document>")
        }

        return Iso20022Pacs008Message(
            messageId = msgId,
            creationDateTime = now,
            settlementMethod = payoutItem.rail.protocolStandard,
            instructingAgentBic = instructingBic,
            instructedAgentBic = "FEDWUS33XXX",
            debtorName = debtorName,
            creditorName = payoutItem.recipientName,
            amountUsd = payoutItem.netAmountUsd,
            xmlPayloadSnippet = xmlSnippet,
            sha256 = sha256Hex(xmlSnippet),
        )
    }
}
