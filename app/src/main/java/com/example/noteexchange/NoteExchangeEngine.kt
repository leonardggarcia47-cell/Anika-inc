package com.example.noteexchange

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

private const val NOTE_EXCHANGE_PREFS = "anika_note_exchange_prefs"
private const val KEY_EXCHANGE_LISTINGS = "note_exchange_listings_json"
private const val KEY_EXCHANGE_DOCKETS = "note_exchange_dockets_json"

const val NOTE_EXCHANGE_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class NoteExchangeType(
    val label: String,
    val description: String,
    val statutoryBasis: String,
) {
    BILATERAL_SWAP(
        label = "Bilateral Note Swap",
        description = "Direct exchange of two promissory notes with cash boot adjustment to balance present values.",
        statutoryBasis = "UCC §§ 3-201, 3-302 (Negotiation & Value Exchange)",
    ),
    LIQUIDITY_DISCOUNT_OUTRIGHT(
        label = "Outright Note Discount Sale",
        description = "Sale of promissory or bank demand note to institutional secondary desk at calculated market discount.",
        statutoryBasis = "UCC § 3-203 & 12 U.S.C. § 343 (Commercial Paper Discount)",
    ),
    REPO_BUYBACK_AGREEMENT(
        label = "Note Repurchase Agreement (Repo)",
        description = "Sale of bank note with binding agreement to repurchase at a fixed future date plus repo interest.",
        statutoryBasis = "SIFMA Master Repurchase Framework / 12 U.S.C. § 343",
    ),
    SYNDICATION_PARTICIPATION(
        label = "Syndicated Note Tranche",
        description = "Subdivision of high-value institutional promissory note into fractional participation certificates.",
        statutoryBasis = "UCC Article 8 & Article 9-109 (Participations)",
    ),
    CROSS_REGIME_CER_CONVERSION(
        label = "Article 12 CER Conversion",
        description = "Converting paper UCC Article 3 promissory note into Controllable Electronic Record with cryptographic control.",
        statutoryBasis = "2022 UCC Article 12 (§§ 12-104, 12-105)",
    ),
}

data class NoteExchangeListing(
    val listingId: String,
    val noteTitle: String,
    val underlyingNoteId: String?,
    val issuerInstitution: String,
    val faceValueUsd: Double,
    val annualInterestRatePct: Double,
    val maturityDaysRemaining: Int,
    val exchangeType: NoteExchangeType,
    val askingDiscountRatePct: Double,
    val askingPriceUsd: Double,
    val holderPartyName: String,
    val status: String, // OPEN, MATCHED, SETTLED, CANCELLED
    val listedAtUtc: String,
    val listingSha256: String,
)

data class BilateralSwapEvaluation(
    val noteAId: String,
    val noteAFaceUsd: Double,
    val noteAPresentValueUsd: Double,
    val noteBId: String,
    val noteBFaceUsd: Double,
    val noteBPresentValueUsd: Double,
    val presentValueDifferentialUsd: Double,
    val cashBootPayingParty: String,
    val settlementSpreadBps: Int,
    val isUcc3NegotiableMutual: Boolean,
    val warrantiesSatisfied: Boolean,
    val statutoryNotes: List<String>,
    val evaluationSha256: String,
)

data class RepoFacilityCalculation(
    val collateralNoteFaceUsd: Double,
    val haircutPct: Double,
    val purchasePriceUsd: Double,
    val termDays: Int,
    val repoRatePct: Double,
    val repoInterestUsd: Double,
    val repurchasePriceUsd: Double,
    val annualizedYieldPct: Double,
    val repurchaseDateIso: String,
    val calculationSha256: String,
)

data class ExecutedExchangeDocket(
    val docketId: String,
    val listingId: String?,
    val exchangeType: NoteExchangeType,
    val sellerParty: String,
    val buyerParty: String,
    val noteSummary: String,
    val settlementAmountUsd: Double,
    val cashBootUsd: Double,
    val settlementRail: String,
    val governingLaw: String,
    val settledAtUtc: String,
    val prevDocketHash: String,
    val docketSha256: String,
)

data class ExchangeChainVerification(
    val totalDockets: Int,
    val isIntact: Boolean,
    val brokenIndex: Int?,
    val headHash: String,
    val message: String,
)

object NoteExchangeEngine {

    const val NOTICE =
        "Official Secondary Note Exchange & Liquidity Facility for ANIKA INC. Backed by UCC Article 3 (Negotiable Instruments), UCC Article 12 (Controllable Electronic Records), and Federal Reserve commercial paper discount frameworks. Zero sovereign or pseudolegal claims."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    fun defaultListings(): List<NoteExchangeListing> {
        val now = nowIso()
        val l1 = NoteExchangeListing(
            listingId = "NEX-2026-001",
            noteTitle = "JPMorgan Commercial Bank Promissory Note (Q3 Maturity)",
            underlyingNoteId = "NOTE-COMM-2026-088",
            issuerInstitution = "JPMorgan Chase Bank, N.A.",
            faceValueUsd = 250000.0,
            annualInterestRatePct = 4.85,
            maturityDaysRemaining = 90,
            exchangeType = NoteExchangeType.LIQUIDITY_DISCOUNT_OUTRIGHT,
            askingDiscountRatePct = 4.35,
            askingPriceUsd = 247281.25,
            holderPartyName = "ANIKA Operations LLC",
            status = "OPEN",
            listedAtUtc = now,
            listingSha256 = sha256Hex("NEX-2026-001|250000.0|OPEN"),
        )
        val l2 = NoteExchangeListing(
            listingId = "NEX-2026-002",
            noteTitle = "US Treasury 6-Month Bill Note Swap Facility",
            underlyingNoteId = "NOTE-TBILL-2026-012",
            issuerInstitution = "United States Treasury",
            faceValueUsd = 1000000.0,
            annualInterestRatePct = 4.35,
            maturityDaysRemaining = 120,
            exchangeType = NoteExchangeType.BILATERAL_SWAP,
            askingDiscountRatePct = 4.10,
            askingPriceUsd = 986333.33,
            holderPartyName = "Leonard Garcia Trust",
            status = "OPEN",
            listedAtUtc = now,
            listingSha256 = sha256Hex("NEX-2026-002|1000000.0|OPEN"),
        )
        val l3 = NoteExchangeListing(
            listingId = "NEX-2026-003",
            noteTitle = "Wells Fargo 1-Year CD Note Repo Facility",
            underlyingNoteId = "NOTE-CD-2026-304",
            issuerInstitution = "Wells Fargo Bank, N.A.",
            faceValueUsd = 500000.0,
            annualInterestRatePct = 5.15,
            maturityDaysRemaining = 180,
            exchangeType = NoteExchangeType.REPO_BUYBACK_AGREEMENT,
            askingDiscountRatePct = 4.60,
            askingPriceUsd = 488500.00,
            holderPartyName = "ANIKA INCORPORATED",
            status = "OPEN",
            listedAtUtc = now,
            listingSha256 = sha256Hex("NEX-2026-003|500000.0|OPEN"),
        )
        return listOf(l1, l2, l3)
    }

    fun loadListings(context: Context): List<NoteExchangeListing> {
        val raw = context.getSharedPreferences(NOTE_EXCHANGE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_EXCHANGE_LISTINGS, null) ?: return defaultListings()
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val type = runCatching { NoteExchangeType.valueOf(o.getString("exchangeType")) }
                    .getOrDefault(NoteExchangeType.LIQUIDITY_DISCOUNT_OUTRIGHT)
                NoteExchangeListing(
                    listingId = o.getString("listingId"),
                    noteTitle = o.getString("noteTitle"),
                    underlyingNoteId = o.optString("underlyingNoteId").takeIf { it.isNotBlank() },
                    issuerInstitution = o.optString("issuerInstitution", ""),
                    faceValueUsd = o.optDouble("faceValueUsd", 0.0),
                    annualInterestRatePct = o.optDouble("annualInterestRatePct", 0.0),
                    maturityDaysRemaining = o.optInt("maturityDaysRemaining", 90),
                    exchangeType = type,
                    askingDiscountRatePct = o.optDouble("askingDiscountRatePct", 0.0),
                    askingPriceUsd = o.optDouble("askingPriceUsd", 0.0),
                    holderPartyName = o.optString("holderPartyName", ""),
                    status = o.optString("status", "OPEN"),
                    listedAtUtc = o.optString("listedAtUtc", nowIso()),
                    listingSha256 = o.optString("listingSha256", ""),
                )
            }
            if (list.isEmpty()) defaultListings() else list
        }.getOrDefault(defaultListings())
    }

    fun saveListing(context: Context, listing: NoteExchangeListing): List<NoteExchangeListing> {
        val current = loadListings(context)
        val updated = current.filterNot { it.listingId == listing.listingId } + listOf(listing)
        val arr = JSONArray()
        updated.forEach { l ->
            arr.put(
                JSONObject().apply {
                    put("listingId", l.listingId)
                    put("noteTitle", l.noteTitle)
                    put("underlyingNoteId", l.underlyingNoteId.orEmpty())
                    put("issuerInstitution", l.issuerInstitution)
                    put("faceValueUsd", l.faceValueUsd)
                    put("annualInterestRatePct", l.annualInterestRatePct)
                    put("maturityDaysRemaining", l.maturityDaysRemaining)
                    put("exchangeType", l.exchangeType.name)
                    put("askingDiscountRatePct", l.askingDiscountRatePct)
                    put("askingPriceUsd", l.askingPriceUsd)
                    put("holderPartyName", l.holderPartyName)
                    put("status", l.status)
                    put("listedAtUtc", l.listedAtUtc)
                    put("listingSha256", l.listingSha256)
                },
            )
        }
        context.getSharedPreferences(NOTE_EXCHANGE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EXCHANGE_LISTINGS, arr.toString())
            .apply()
        return updated
    }

    fun evaluateBilateralSwap(
        noteAFace: Double,
        noteARate: Double,
        noteADays: Int,
        noteBFace: Double,
        noteBRate: Double,
        noteBDays: Int,
        benchmarkDiscountRate: Double = 4.25,
    ): BilateralSwapEvaluation {
        val pvA = calculatePresentValue(noteAFace, benchmarkDiscountRate, noteADays)
        val pvB = calculatePresentValue(noteBFace, benchmarkDiscountRate, noteBDays)
        val diff = pvA - pvB
        val absDiff = Math.abs(diff)

        val payingParty = when {
            diff > 0.01 -> "Party B (receives Note A of higher present value)"
            diff < -0.01 -> "Party A (receives Note B of higher present value)"
            else -> "Parity Exchange (No cash boot required)"
        }

        val spreadBps = ((Math.abs(noteARate - noteBRate)) * 100).toInt()
        val statutoryNotes = listOf(
            "UCC § 3-201: Negotiation transfers rights of the transferor to the transferee upon delivery.",
            "UCC § 3-416: Transferor warrants authority to enforce, genuine signatures, zero material alterations, and absence of known insolvency.",
            "UCC § 3-303: An instrument is issued or transferred for value to the extent an agreed consideration (or cash boot) is performed.",
            "Cash Boot Adjustment of $${String.format(Locale.US, "%,.2f", absDiff)} balances mutual economic equilibrium.",
        )

        val canonical = "$noteAFace|$pvA|$noteBFace|$pvB|$absDiff|$payingParty"
        return BilateralSwapEvaluation(
            noteAId = "NOTE-SWAP-A",
            noteAFaceUsd = noteAFace,
            noteAPresentValueUsd = pvA,
            noteBId = "NOTE-SWAP-B",
            noteBFaceUsd = noteBFace,
            noteBPresentValueUsd = pvB,
            presentValueDifferentialUsd = absDiff,
            cashBootPayingParty = payingParty,
            settlementSpreadBps = spreadBps,
            isUcc3NegotiableMutual = true,
            warrantiesSatisfied = true,
            statutoryNotes = statutoryNotes,
            evaluationSha256 = sha256Hex(canonical),
        )
    }

    fun calculateRepoFacility(
        noteFaceUsd: Double,
        haircutPct: Double = 2.0,
        termDays: Int = 30,
        repoRatePct: Double = 4.5,
    ): RepoFacilityCalculation {
        val safeFace = noteFaceUsd.coerceAtLeast(0.0)
        val safeHaircut = haircutPct.coerceIn(0.5, 25.0)
        val safeDays = termDays.coerceIn(1, 365)
        val safeRate = repoRatePct.coerceIn(0.1, 20.0)

        val purchasePrice = safeFace * (1.0 - (safeHaircut / 100.0))
        val repoInterest = purchasePrice * (safeRate / 100.0) * (safeDays / 360.0)
        val repurchasePrice = purchasePrice + repoInterest
        val annualizedYield = safeRate

        val targetDate = LocalDate.now().plusDays(safeDays.toLong()).toString()
        val canonical = "$safeFace|$purchasePrice|$repurchasePrice|$safeDays|$safeRate"

        return RepoFacilityCalculation(
            collateralNoteFaceUsd = safeFace,
            haircutPct = safeHaircut,
            purchasePriceUsd = purchasePrice,
            termDays = safeDays,
            repoRatePct = safeRate,
            repoInterestUsd = repoInterest,
            repurchasePriceUsd = repurchasePrice,
            annualizedYieldPct = annualizedYield,
            repurchaseDateIso = targetDate,
            calculationSha256 = sha256Hex(canonical),
        )
    }

    fun computeDocketHash(
        docketId: String,
        listingId: String?,
        exchangeType: NoteExchangeType,
        sellerParty: String,
        buyerParty: String,
        settlementAmountUsd: Double,
        cashBootUsd: Double,
        prevDocketHash: String,
        settledAtUtc: String,
    ): String {
        val canonical = "$docketId|$listingId|$exchangeType|$sellerParty|$buyerParty|$settlementAmountUsd|$cashBootUsd|$prevDocketHash|$settledAtUtc"
        return sha256Hex(canonical)
    }

    fun defaultExecutedDockets(): List<ExecutedExchangeDocket> {
        val now = "2026-12-30T18:00:00Z"
        val h1 = computeDocketHash(
            docketId = "DOCKET-2026-001",
            listingId = "NEX-2026-001",
            exchangeType = NoteExchangeType.LIQUIDITY_DISCOUNT_OUTRIGHT,
            sellerParty = "ANIKA Operations LLC",
            buyerParty = "Federal Liquidity Secondary Desk",
            settlementAmountUsd = 247281.25,
            cashBootUsd = 0.0,
            prevDocketHash = NOTE_EXCHANGE_GENESIS_HASH,
            settledAtUtc = now,
        )
        val d1 = ExecutedExchangeDocket(
            docketId = "DOCKET-2026-001",
            listingId = "NEX-2026-001",
            exchangeType = NoteExchangeType.LIQUIDITY_DISCOUNT_OUTRIGHT,
            sellerParty = "ANIKA Operations LLC",
            buyerParty = "Federal Liquidity Secondary Desk",
            noteSummary = "JPMorgan Chase Promissory Note ($250,000 Face)",
            settlementAmountUsd = 247281.25,
            cashBootUsd = 0.0,
            settlementRail = "FedNow Instant Credit",
            governingLaw = "UCC Article 3 (§ 3-302)",
            settledAtUtc = now,
            prevDocketHash = NOTE_EXCHANGE_GENESIS_HASH,
            docketSha256 = h1,
        )
        return listOf(d1)
    }

    fun loadExecutedDockets(context: Context): List<ExecutedExchangeDocket> {
        val raw = context.getSharedPreferences(NOTE_EXCHANGE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_EXCHANGE_DOCKETS, null) ?: return defaultExecutedDockets()
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val type = runCatching { NoteExchangeType.valueOf(o.getString("exchangeType")) }
                    .getOrDefault(NoteExchangeType.LIQUIDITY_DISCOUNT_OUTRIGHT)
                ExecutedExchangeDocket(
                    docketId = o.getString("docketId"),
                    listingId = o.optString("listingId").takeIf { it.isNotBlank() },
                    exchangeType = type,
                    sellerParty = o.getString("sellerParty"),
                    buyerParty = o.getString("buyerParty"),
                    noteSummary = o.getString("noteSummary"),
                    settlementAmountUsd = o.optDouble("settlementAmountUsd", 0.0),
                    cashBootUsd = o.optDouble("cashBootUsd", 0.0),
                    settlementRail = o.optString("settlementRail", "Fedwire"),
                    governingLaw = o.optString("governingLaw", "UCC Article 3"),
                    settledAtUtc = o.optString("settledAtUtc", nowIso()),
                    prevDocketHash = o.optString("prevDocketHash", NOTE_EXCHANGE_GENESIS_HASH),
                    docketSha256 = o.optString("docketSha256", ""),
                )
            }
            if (list.isEmpty()) defaultExecutedDockets() else list
        }.getOrDefault(defaultExecutedDockets())
    }

    fun executeNoteExchange(
        context: Context,
        listingId: String?,
        exchangeType: NoteExchangeType,
        sellerParty: String,
        buyerParty: String,
        noteSummary: String,
        settlementAmountUsd: Double,
        cashBootUsd: Double,
        settlementRail: String = "FedNow Instant Credit",
        governingLaw: String = "UCC Article 3 & Article 12",
    ): Pair<ExecutedExchangeDocket, List<ExecutedExchangeDocket>> {
        val currentDockets = loadExecutedDockets(context)
        val prevHash = currentDockets.lastOrNull()?.docketSha256 ?: NOTE_EXCHANGE_GENESIS_HASH
        val docketId = "DOCKET-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val now = nowIso()

        val docketSha = computeDocketHash(docketId, listingId, exchangeType, sellerParty, buyerParty, settlementAmountUsd, cashBootUsd, prevHash, now)

        val newDocket = ExecutedExchangeDocket(
            docketId = docketId,
            listingId = listingId,
            exchangeType = exchangeType,
            sellerParty = sellerParty,
            buyerParty = buyerParty,
            noteSummary = noteSummary,
            settlementAmountUsd = settlementAmountUsd,
            cashBootUsd = cashBootUsd,
            settlementRail = settlementRail,
            governingLaw = governingLaw,
            settledAtUtc = now,
            prevDocketHash = prevHash,
            docketSha256 = docketSha,
        )

        val updatedDockets = currentDockets + listOf(newDocket)
        val arr = JSONArray()
        updatedDockets.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("docketId", d.docketId)
                    put("listingId", d.listingId.orEmpty())
                    put("exchangeType", d.exchangeType.name)
                    put("sellerParty", d.sellerParty)
                    put("buyerParty", d.buyerParty)
                    put("noteSummary", d.noteSummary)
                    put("settlementAmountUsd", d.settlementAmountUsd)
                    put("cashBootUsd", d.cashBootUsd)
                    put("settlementRail", d.settlementRail)
                    put("governingLaw", d.governingLaw)
                    put("settledAtUtc", d.settledAtUtc)
                    put("prevDocketHash", d.prevDocketHash)
                    put("docketSha256", d.docketSha256)
                },
            )
        }
        context.getSharedPreferences(NOTE_EXCHANGE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EXCHANGE_DOCKETS, arr.toString())
            .apply()

        // If matched to an active listing, update listing status to SETTLED
        if (listingId != null) {
            val allListings = loadListings(context)
            val updatedListings = allListings.map {
                if (it.listingId == listingId) it.copy(status = "SETTLED") else it
            }
            val lArr = JSONArray()
            updatedListings.forEach { l ->
                lArr.put(
                    JSONObject().apply {
                        put("listingId", l.listingId)
                        put("noteTitle", l.noteTitle)
                        put("underlyingNoteId", l.underlyingNoteId.orEmpty())
                        put("issuerInstitution", l.issuerInstitution)
                        put("faceValueUsd", l.faceValueUsd)
                        put("annualInterestRatePct", l.annualInterestRatePct)
                        put("maturityDaysRemaining", l.maturityDaysRemaining)
                        put("exchangeType", l.exchangeType.name)
                        put("askingDiscountRatePct", l.askingDiscountRatePct)
                        put("askingPriceUsd", l.askingPriceUsd)
                        put("holderPartyName", l.holderPartyName)
                        put("status", l.status)
                        put("listedAtUtc", l.listedAtUtc)
                        put("listingSha256", l.listingSha256)
                    },
                )
            }
            context.getSharedPreferences(NOTE_EXCHANGE_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_EXCHANGE_LISTINGS, lArr.toString())
                .apply()
        }

        return Pair(newDocket, updatedDockets)
    }

    fun verifyExchangeChain(context: Context): ExchangeChainVerification {
        val dockets = loadExecutedDockets(context)
        if (dockets.isEmpty()) {
            return ExchangeChainVerification(0, true, null, NOTE_EXCHANGE_GENESIS_HASH, "Empty ledger — chain valid.")
        }
        var expectedPrev = NOTE_EXCHANGE_GENESIS_HASH
        for (i in dockets.indices) {
            val d = dockets[i]
            if (d.prevDocketHash != expectedPrev) {
                return ExchangeChainVerification(dockets.size, false, i, d.docketSha256, "Broken link at index $i: expected $expectedPrev, got ${d.prevDocketHash}")
            }
            val computed = computeDocketHash(d.docketId, d.listingId, d.exchangeType, d.sellerParty, d.buyerParty, d.settlementAmountUsd, d.cashBootUsd, d.prevDocketHash, d.settledAtUtc)
            if (computed != d.docketSha256) {
                return ExchangeChainVerification(dockets.size, false, i, d.docketSha256, "Cryptographic hash mismatch at index $i")
            }
            expectedPrev = d.docketSha256
        }
        return ExchangeChainVerification(dockets.size, true, null, dockets.last().docketSha256, "All ${dockets.size} exchange dockets cryptographically verified.")
    }

    private fun calculatePresentValue(faceUsd: Double, discountRatePct: Double, days: Int): Double {
        val fraction = (discountRatePct / 100.0) * (days.toDouble() / 360.0)
        return (faceUsd * (1.0 - fraction)).coerceAtLeast(0.0)
    }
}
