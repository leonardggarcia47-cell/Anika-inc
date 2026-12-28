package com.example.casino

import android.content.Context
import com.example.export.ProfitLogEntry
import com.example.export.RoyaltySplitLogEntry
import org.json.JSONArray
import org.json.JSONObject

data class CasinoState(
    val chipBalance: Long = 1_000L,
    val totalWon: Long = 0L,
    val totalLost: Long = 0L,
    val biggestWin: Long = 0L,
    val gamesPlayed: Int = 0,
    val currentBet: Long = 10L,
    val activeTab: CasinoTab = CasinoTab.LOBBY,
    val message: String = "Welcome to Casino Royale! Play with free virtual chips.",

    // Slots State
    val slotReels: List<String> = listOf("7️⃣", "💎", "⭐"),
    val isSpinning: Boolean = false,
    val lastSlotWin: Long = 0L,

    // Blackjack State
    val bjPlayerHand: List<BjCard> = emptyList(),
    val bjDealerHand: List<BjCard> = emptyList(),
    val bjGameState: BjGameState = BjGameState.BETTING,
    val bjBet: Long = 0L,
    val bjResultText: String = "",

    // Roulette State
    val rouletteBetType: RouletteBetType = RouletteBetType.RED,
    val rouletteBetNumber: Int = 17,
    val rouletteWinningNumber: Int = -1,
    val rouletteWinningColor: RouletteColor? = null,
    val recentRouletteNumbers: List<Int> = emptyList(),
    val isSpinningWheel: Boolean = false,
    val rouletteResultText: String = "",

    // Dice State
    val dice1: Int = 3,
    val dice2: Int = 4,
    val diceGuess: DiceGuess = DiceGuess.HIGH,
    val isRollingDice: Boolean = false,
    val diceResultText: String = "",

    // Exportable Profit & Royalty Split Logs (local only)
    val profitLogs: List<ProfitLogEntry> = emptyList(),
    val royaltyLogs: List<RoyaltySplitLogEntry> = emptyList(),
) {
    val netChipProfit: Long
        get() = totalWon - totalLost

    val bjPlayerScore: Int
        get() = calculateBlackjackScore(bjPlayerHand)

    val bjDealerVisibleScore: Int
        get() = calculateBlackjackScore(bjDealerHand)

    val canDoubleDown: Boolean
        get() = bjGameState == BjGameState.PLAYING &&
            bjPlayerHand.size == 2 &&
            chipBalance >= bjBet
}

enum class CasinoTab(val label: String, val testTag: String) {
    LOBBY("Lobby", "casino_tab_lobby"),
    SLOTS("Slots", "casino_tab_slots"),
    BLACKJACK("21", "casino_tab_blackjack"),
    ROULETTE("Roulette", "casino_tab_roulette"),
    DICE("Dice", "casino_tab_dice"),
    CASHIER("Cashier", "casino_tab_cashier"),
}

data class BjCard(
    val suit: String,
    val rank: String,
    val value: Int,
    val faceUp: Boolean = true,
)

enum class BjGameState {
    BETTING,
    PLAYING,
    DEALER_TURN,
    ROUND_OVER,
}

enum class RouletteColor {
    GREEN,
    RED,
    BLACK,
}

enum class RouletteBetType(val label: String, val payoutText: String) {
    RED("Red", "2x"),
    BLACK("Black", "2x"),
    EVEN("Even", "2x"),
    ODD("Odd", "2x"),
    LOW_1_18("1–18", "2x"),
    HIGH_19_36("19–36", "2x"),
    STRAIGHT("Number", "36x"),
}

enum class DiceGuess(val label: String, val payoutText: String) {
    LOW("Low 2–6", "2x"),
    HIGH("High 8–12", "2x"),
    SEVEN("Lucky 7", "5x"),
    DOUBLES("Doubles", "5x"),
}

fun calculateBlackjackScore(hand: List<BjCard>): Int {
    var score = hand.filter { it.faceUp }.sumOf { it.value }
    var aces = hand.count { it.faceUp && it.rank == "A" }
    while (score > 21 && aces > 0) {
        score -= 10
        aces--
    }
    return score
}

data class PersistedCasinoProfile(
    val chipBalance: Long = 1_000L,
    val totalWon: Long = 0L,
    val totalLost: Long = 0L,
    val biggestWin: Long = 0L,
    val gamesPlayed: Int = 0,
    val profitLogs: List<ProfitLogEntry> = emptyList(),
    val royaltyLogs: List<RoyaltySplitLogEntry> = emptyList(),
)

interface CasinoChipStore {
    fun load(): PersistedCasinoProfile
    fun save(profile: PersistedCasinoProfile)
}

class InMemoryCasinoChipStore(
    initial: PersistedCasinoProfile = PersistedCasinoProfile(),
) : CasinoChipStore {
    private var current = initial
    override fun load(): PersistedCasinoProfile = current
    override fun save(profile: PersistedCasinoProfile) {
        current = profile
    }
}

class PrefsCasinoChipStore(context: Context) : CasinoChipStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "casino_royale_chips",
        Context.MODE_PRIVATE,
    )

    override fun load(): PersistedCasinoProfile = PersistedCasinoProfile(
        chipBalance = prefs.getLong("chip_balance", 1_000L).coerceAtLeast(0L),
        totalWon = prefs.getLong("total_won", 0L).coerceAtLeast(0L),
        totalLost = prefs.getLong("total_lost", 0L).coerceAtLeast(0L),
        biggestWin = prefs.getLong("biggest_win", 0L).coerceAtLeast(0L),
        gamesPlayed = prefs.getInt("games_played", 0).coerceAtLeast(0),
        profitLogs = decodeProfitLogs(prefs.getString("profit_logs_json", null)),
        royaltyLogs = decodeRoyaltyLogs(prefs.getString("royalty_logs_json", null)),
    )

    override fun save(profile: PersistedCasinoProfile) {
        prefs.edit()
            .putLong("chip_balance", profile.chipBalance)
            .putLong("total_won", profile.totalWon)
            .putLong("total_lost", profile.totalLost)
            .putLong("biggest_win", profile.biggestWin)
            .putInt("games_played", profile.gamesPlayed)
            .putString("profit_logs_json", encodeProfitLogs(profile.profitLogs))
            .putString("royalty_logs_json", encodeRoyaltyLogs(profile.royaltyLogs))
            .apply()
    }

    private fun encodeProfitLogs(entries: List<ProfitLogEntry>): String {
        val arr = JSONArray()
        entries.take(100).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("timestampUtc", e.timestampUtc)
                    put("source", e.source)
                    put("unitLabel", e.unitLabel)
                    put("stakeOrCost", e.stakeOrCost)
                    put("payoutOrRevenue", e.payoutOrRevenue)
                    put("netProfit", e.netProfit)
                    put("status", e.status)
                    put("notes", e.notes)
                },
            )
        }
        return arr.toString()
    }

    private fun decodeProfitLogs(raw: String?): List<ProfitLogEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ProfitLogEntry(
                            id = o.optString("id"),
                            timestampUtc = o.optString("timestampUtc"),
                            source = o.optString("source"),
                            unitLabel = o.optString("unitLabel", "Chips"),
                            stakeOrCost = o.optDouble("stakeOrCost", 0.0),
                            payoutOrRevenue = o.optDouble("payoutOrRevenue", 0.0),
                            netProfit = o.optDouble("netProfit", 0.0),
                            status = o.optString("status"),
                            notes = o.optString("notes"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeRoyaltyLogs(entries: List<RoyaltySplitLogEntry>): String {
        val arr = JSONArray()
        entries.take(100).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("timestampUtc", e.timestampUtc)
                    put("partnerName", e.partnerName)
                    put("agreementRef", e.agreementRef)
                    put("assetOrScope", e.assetOrScope)
                    put("grossBaseUsd", e.grossBaseUsd)
                    put("royaltyRatePercent", e.royaltyRatePercent)
                    put("incomingRoyaltyUsd", e.incomingRoyaltyUsd)
                    put("creatorPaidOutUsd", e.creatorPaidOutUsd)
                    put("status", e.status)
                    put("notes", e.notes)
                },
            )
        }
        return arr.toString()
    }

    private fun decodeRoyaltyLogs(raw: String?): List<RoyaltySplitLogEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        RoyaltySplitLogEntry(
                            id = o.optString("id"),
                            timestampUtc = o.optString("timestampUtc"),
                            partnerName = o.optString("partnerName"),
                            agreementRef = o.optString("agreementRef"),
                            assetOrScope = o.optString("assetOrScope"),
                            grossBaseUsd = o.optDouble("grossBaseUsd", 0.0),
                            royaltyRatePercent = o.optDouble("royaltyRatePercent", 0.0),
                            incomingRoyaltyUsd = o.optDouble("incomingRoyaltyUsd", 0.0),
                            creatorPaidOutUsd = o.optDouble("creatorPaidOutUsd", 0.0),
                            status = o.optString("status"),
                            notes = o.optString("notes"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
