package com.example.casino

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.export.ProfitLogEntry
import com.example.export.RoyaltyProfitExportEngine
import com.example.export.RoyaltyProfitExportPayload
import com.example.export.RoyaltySplitLogEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

class CasinoViewModel(
    private val chipStore: CasinoChipStore = InMemoryCasinoChipStore(),
    private val random: Random = Random.Default,
    private val animStepMs: Long = 80L,
) : ViewModel() {

    private val _state: MutableStateFlow<CasinoState>
    val state: StateFlow<CasinoState>

    init {
        val saved = chipStore.load()
        val initialBet = minOf(10L, saved.chipBalance).coerceAtLeast(5L)
        _state = MutableStateFlow(
            CasinoState(
                chipBalance = saved.chipBalance,
                totalWon = saved.totalWon,
                totalLost = saved.totalLost,
                biggestWin = saved.biggestWin,
                gamesPlayed = saved.gamesPlayed,
                currentBet = initialBet,
                profitLogs = saved.profitLogs,
                royaltyLogs = saved.royaltyLogs,
            ),
        )
        state = _state.asStateFlow()
    }

    private fun updateAndPersist(transform: (CasinoState) -> CasinoState) {
        val updated = transform(_state.value)
        _state.value = updated
        chipStore.save(
            PersistedCasinoProfile(
                chipBalance = updated.chipBalance,
                totalWon = updated.totalWon,
                totalLost = updated.totalLost,
                biggestWin = updated.biggestWin,
                gamesPlayed = updated.gamesPlayed,
                profitLogs = updated.profitLogs,
                royaltyLogs = updated.royaltyLogs,
            ),
        )
    }

    private fun newProfitEntry(
        game: String,
        bet: Long,
        payout: Long,
        status: String,
        notes: String,
    ): ProfitLogEntry = ProfitLogEntry(
        id = "RND-${UUID.randomUUID().toString().take(8).uppercase()}",
        timestampUtc = RoyaltyProfitExportEngine.nowIsoUtc(),
        source = game,
        unitLabel = "Chips",
        stakeOrCost = bet.toDouble(),
        payoutOrRevenue = payout.toDouble(),
        netProfit = (payout - bet).toDouble(),
        status = status,
        notes = notes,
    )

    fun setStatusMessage(msg: String) {
        _state.value = _state.value.copy(message = msg)
    }

    fun addRoyaltySplitLog(
        partnerName: String,
        assetOrScope: String,
        grossBaseUsd: Double,
        royaltyRatePercent: Double,
        notes: String = "",
    ): Boolean {
        val cleanPartner = partnerName.trim()
        if (cleanPartner.isEmpty() || !grossBaseUsd.isFinite() || grossBaseUsd <= 0.0 ||
            !royaltyRatePercent.isFinite() || royaltyRatePercent <= 0.0 || royaltyRatePercent > 100.0
        ) {
            setStatusMessage("Enter a partner name, gross base > $0, and royalty rate between 0.1% and 100%.")
            return false
        }
        val incomingUsd = Math.round(grossBaseUsd * (royaltyRatePercent / 100.0) * 100.0) / 100.0
        val entry = RoyaltySplitLogEntry(
            id = "ROY-${UUID.randomUUID().toString().take(8).uppercase()}",
            timestampUtc = RoyaltyProfitExportEngine.nowIsoUtc(),
            partnerName = cleanPartner,
            agreementRef = "SPLIT-LOCAL-${_state.value.royaltyLogs.size + 1}",
            assetOrScope = assetOrScope.trim().ifBlank { "Creator IP / Revenue Share" },
            grossBaseUsd = grossBaseUsd,
            royaltyRatePercent = royaltyRatePercent,
            incomingRoyaltyUsd = incomingUsd,
            creatorPaidOutUsd = 0.0,
            status = "INCOMING_LOGGED",
            notes = notes.trim().ifBlank { "Paid to creator (0% paid out by creator)" },
        )
        updateAndPersist { current ->
            current.copy(
                royaltyLogs = (listOf(entry) + current.royaltyLogs).take(100),
                message = "Logged incoming royalty split: $cleanPartner ($${String.format(java.util.Locale.US, "%.2f", incomingUsd)} owed to creator).",
            )
        }
        return true
    }

    fun removeRoyaltySplitLog(id: String) {
        updateAndPersist { current ->
            current.copy(
                royaltyLogs = current.royaltyLogs.filterNot { it.id == id },
                message = "Removed royalty split entry.",
            )
        }
    }

    fun clearExportLogs() {
        updateAndPersist { current ->
            current.copy(
                profitLogs = emptyList(),
                royaltyLogs = emptyList(),
                message = "Cleared local profit and royalty split logs.",
            )
        }
    }

    fun buildExportPayload(current: CasinoState = _state.value): RoyaltyProfitExportPayload {
        val totalGrossBase = current.royaltyLogs.sumOf { it.grossBaseUsd }
        val totalIncomingRoyalties = current.royaltyLogs.sumOf { it.incomingRoyaltyUsd }
        return RoyaltyProfitExportPayload(
            reportTitle = "Royalty Split Logs & Profit Records Summary",
            beneficiary = "Leonard Garcia / Anika Incorporated",
            generatedAtUtc = RoyaltyProfitExportEngine.nowIsoUtc(),
            profitUnitLabel = "Chips",
            totalGrossRevenueUsd = totalGrossBase,
            totalIncomingRoyaltiesUsd = totalIncomingRoyalties,
            totalCreatorPaidOutUsd = 0.0,
            totalProfitAmount = current.totalWon.toDouble(),
            totalLossAmount = current.totalLost.toDouble(),
            netProfitAmount = current.netChipProfit.toDouble(),
            royaltyLogs = current.royaltyLogs,
            profitLogs = current.profitLogs,
            disclosureNote = "Local record export only. Casino Royale balances and round logs use virtual entertainment chips with no real-money value. Royalty split logs are local calculations only (0.0% / $0.00 paid out by creator).",
        )
    }

    fun selectTab(tab: CasinoTab) {
        _state.value = _state.value.copy(activeTab = tab)
    }

    fun setBet(bet: Long) {
        val clamped = bet.coerceIn(5L, _state.value.chipBalance.coerceAtLeast(5L))
        _state.value = _state.value.copy(currentBet = clamped)
    }

    fun claimDailyBonus() {
        val bonus = 500L
        updateAndPersist { current ->
            current.copy(
                chipBalance = current.chipBalance + bonus,
                message = "Added $bonus bonus chips! Bankroll ready.",
            )
        }
    }

    fun resetBankroll() {
        updateAndPersist { current ->
            current.copy(
                chipBalance = 1_000L,
                currentBet = 10L,
                message = "Bankroll reset to 1,000 virtual chips.",
            )
        }
    }

    fun reloadFromStore() {
        val saved = chipStore.load()
        _state.value = CasinoState(
            chipBalance = saved.chipBalance,
            totalWon = saved.totalWon,
            totalLost = saved.totalLost,
            biggestWin = saved.biggestWin,
            gamesPlayed = saved.gamesPlayed,
            currentBet = minOf(10L, saved.chipBalance).coerceAtLeast(5L),
            profitLogs = saved.profitLogs,
            royaltyLogs = saved.royaltyLogs,
        )
    }

    // --- SLOTS LOGIC ---
    val slotSymbols = listOf("🍒", "🍋", "🍊", "🔔", "💎", "7️⃣", "⭐")

    fun spinSlots() {
        val bet = _state.value.currentBet
        if (_state.value.isSpinning) return
        if (_state.value.chipBalance < bet) {
            _state.value = _state.value.copy(
                message = "Insufficient chips ($bet needed). Open Cashier to claim free chips.",
            )
            return
        }

        viewModelScope.launch {
            updateAndPersist {
                it.copy(
                    chipBalance = it.chipBalance - bet,
                    isSpinning = true,
                    lastSlotWin = 0L,
                    message = "Spinning the reels for $bet chips...",
                )
            }

            if (animStepMs > 0L) {
                repeat(5) {
                    delay(animStepMs)
                    _state.value = _state.value.copy(
                        slotReels = listOf(
                            slotSymbols[random.nextInt(slotSymbols.size)],
                            slotSymbols[random.nextInt(slotSymbols.size)],
                            slotSymbols[random.nextInt(slotSymbols.size)],
                        ),
                    )
                }
            }

            val r1 = slotSymbols[random.nextInt(slotSymbols.size)]
            val r2 = slotSymbols[random.nextInt(slotSymbols.size)]
            val r3 = slotSymbols[random.nextInt(slotSymbols.size)]
            val finalReels = listOf(r1, r2, r3)

            val winAmount = when {
                r1 == "7️⃣" && r2 == "7️⃣" && r3 == "7️⃣" -> bet * 50L
                r1 == "💎" && r2 == "💎" && r3 == "💎" -> bet * 25L
                r1 == "⭐" && r2 == "⭐" && r3 == "⭐" -> bet * 15L
                r1 == r2 && r2 == r3 -> bet * 10L
                r1 == r2 || r2 == r3 || r1 == r3 -> bet * 2L
                else -> 0L
            }

            val msg = if (winAmount > 0L) {
                "WINNER! ${finalReels.joinToString(" ")} pays $winAmount chips!"
            } else {
                "${finalReels.joinToString(" ")} — No match this spin."
            }

            val logEntry = newProfitEntry(
                game = "Slots",
                bet = bet,
                payout = winAmount,
                status = if (winAmount > 0L) "WIN" else "LOSS",
                notes = "Reels: ${finalReels.joinToString(" ")}",
            )

            updateAndPersist { current ->
                current.copy(
                    slotReels = finalReels,
                    isSpinning = false,
                    chipBalance = current.chipBalance + winAmount,
                    totalWon = current.totalWon + winAmount,
                    totalLost = current.totalLost + if (winAmount == 0L) bet else 0L,
                    biggestWin = maxOf(current.biggestWin, winAmount),
                    gamesPlayed = current.gamesPlayed + 1,
                    lastSlotWin = winAmount,
                    profitLogs = (listOf(logEntry) + current.profitLogs).take(100),
                    message = msg,
                )
            }
        }
    }

    // --- BLACKJACK LOGIC ---
    private val suits = listOf("♠", "♥", "♦", "♣")
    private val ranks = listOf("2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "A")
    private var shoe = mutableListOf<BjCard>()

    private fun drawCard(faceUp: Boolean = true): BjCard {
        if (shoe.size < 12) {
            val freshDeck = buildList {
                repeat(2) {
                    for (suit in suits) {
                        for (rank in ranks) {
                            val value = when (rank) {
                                "A" -> 11
                                "J", "Q", "K" -> 10
                                else -> rank.toInt()
                            }
                            add(BjCard(suit, rank, value, faceUp = true))
                        }
                    }
                }
            }.shuffled(random)
            shoe.clear()
            shoe.addAll(freshDeck)
        }
        return shoe.removeAt(0).copy(faceUp = faceUp)
    }

    fun startBlackjackGame() {
        if (_state.value.bjGameState == BjGameState.PLAYING ||
            _state.value.bjGameState == BjGameState.DEALER_TURN
        ) {
            return
        }
        val bet = _state.value.currentBet
        if (_state.value.chipBalance < bet) {
            _state.value = _state.value.copy(
                message = "Not enough chips for Blackjack ($bet needed). Open Cashier for free chips.",
            )
            return
        }

        val pCards = listOf(drawCard(), drawCard())
        val dCards = listOf(drawCard(), drawCard(faceUp = false))

        val pScore = calculateBlackjackScore(pCards)
        if (pScore == 21) {
            val winnings = bet + (bet * 3L) / 2L
            val revealedDealer = dCards.map { it.copy(faceUp = true) }
            val dealerBlackjack = calculateBlackjackScore(revealedDealer) == 21
            if (dealerBlackjack) {
                val logEntry = newProfitEntry("Blackjack 21", bet, bet, "PUSH", "Natural 21 push")
                updateAndPersist { current ->
                    current.copy(
                        bjPlayerHand = pCards,
                        bjDealerHand = revealedDealer,
                        bjGameState = BjGameState.ROUND_OVER,
                        bjBet = bet,
                        gamesPlayed = current.gamesPlayed + 1,
                        profitLogs = (listOf(logEntry) + current.profitLogs).take(100),
                        bjResultText = "Both 21! Push — $bet chips returned.",
                        message = "Push on natural 21! $bet chips returned.",
                    )
                }
            } else {
                val logEntry = newProfitEntry("Blackjack 21", bet, winnings, "BLACKJACK_WIN", "Natural 21 (3:2 payout)")
                updateAndPersist { current ->
                    current.copy(
                        chipBalance = current.chipBalance - bet + winnings,
                        totalWon = current.totalWon + winnings,
                        biggestWin = maxOf(current.biggestWin, winnings),
                        gamesPlayed = current.gamesPlayed + 1,
                        bjPlayerHand = pCards,
                        bjDealerHand = revealedDealer,
                        bjGameState = BjGameState.ROUND_OVER,
                        bjBet = bet,
                        profitLogs = (listOf(logEntry) + current.profitLogs).take(100),
                        bjResultText = "BLACKJACK! Won $winnings chips (3:2 payout).",
                        message = "Blackjack! Won $winnings chips.",
                    )
                }
            }
            return
        }

        updateAndPersist { current ->
            current.copy(
                chipBalance = current.chipBalance - bet,
                bjPlayerHand = pCards,
                bjDealerHand = dCards,
                bjGameState = BjGameState.PLAYING,
                bjBet = bet,
                bjResultText = "",
                message = "Your hand: $pScore. Hit, Stand, or Double.",
            )
        }
    }

    fun bjHit() {
        if (_state.value.bjGameState != BjGameState.PLAYING) return
        val newHand = _state.value.bjPlayerHand + drawCard()
        val score = calculateBlackjackScore(newHand)

        if (score > 21) {
            val lost = _state.value.bjBet
            val revealedDealer = _state.value.bjDealerHand.map { it.copy(faceUp = true) }
            val logEntry = newProfitEntry("Blackjack 21", lost, 0L, "LOSS", "Player bust ($score)")
            updateAndPersist { current ->
                current.copy(
                    bjPlayerHand = newHand,
                    bjDealerHand = revealedDealer,
                    bjGameState = BjGameState.ROUND_OVER,
                    totalLost = current.totalLost + lost,
                    gamesPlayed = current.gamesPlayed + 1,
                    profitLogs = (listOf(logEntry) + current.profitLogs).take(100),
                    bjResultText = "Bust with $score! Lost $lost chips.",
                    message = "Bust ($score)! Dealer wins.",
                )
            }
        } else if (score == 21) {
            _state.value = _state.value.copy(bjPlayerHand = newHand)
            bjStand()
        } else {
            _state.value = _state.value.copy(
                bjPlayerHand = newHand,
                message = "Your hand: $score. Hit or Stand?",
            )
        }
    }

    fun bjDoubleDown() {
        val s = _state.value
        if (!s.canDoubleDown) return
        val extraBet = s.bjBet
        val doubledHand = s.bjPlayerHand + drawCard()
        val score = calculateBlackjackScore(doubledHand)

        if (score > 21) {
            val totalBet = extraBet * 2L
            val revealedDealer = s.bjDealerHand.map { it.copy(faceUp = true) }
            val logEntry = newProfitEntry("Blackjack 21", totalBet, 0L, "LOSS", "Double Down bust ($score)")
            updateAndPersist { current ->
                current.copy(
                    chipBalance = current.chipBalance - extraBet,
                    bjPlayerHand = doubledHand,
                    bjDealerHand = revealedDealer,
                    bjBet = totalBet,
                    bjGameState = BjGameState.ROUND_OVER,
                    totalLost = current.totalLost + totalBet,
                    gamesPlayed = current.gamesPlayed + 1,
                    profitLogs = (listOf(logEntry) + current.profitLogs).take(100),
                    bjResultText = "Double Down bust ($score)! Lost $totalBet chips.",
                    message = "Double Down bust ($score).",
                )
            }
        } else {
            updateAndPersist { current ->
                current.copy(
                    chipBalance = current.chipBalance - extraBet,
                    bjPlayerHand = doubledHand,
                    bjBet = extraBet * 2L,
                )
            }
            bjStand()
        }
    }

    fun bjStand() {
        if (_state.value.bjGameState != BjGameState.PLAYING) return
        _state.value = _state.value.copy(
            bjGameState = BjGameState.DEALER_TURN,
            message = "Dealer revealing hand...",
        )

        viewModelScope.launch {
            if (animStepMs > 0L) delay(animStepMs * 3L)
            var dHand = _state.value.bjDealerHand.map { it.copy(faceUp = true) }
            var dScore = calculateBlackjackScore(dHand)

            while (dScore < 17) {
                if (animStepMs > 0L) delay(animStepMs * 3L)
                dHand = dHand + drawCard()
                dScore = calculateBlackjackScore(dHand)
            }

            val pScore = calculateBlackjackScore(_state.value.bjPlayerHand)
            val bet = _state.value.bjBet

            val (resultText, payout, won, lost) = when {
                dScore > 21 -> {
                    val w = bet * 2L
                    BjOutcome("Dealer busts ($dScore)! Won $w chips.", w, w, 0L)
                }
                pScore > dScore -> {
                    val w = bet * 2L
                    BjOutcome("You win $w chips ($pScore vs dealer $dScore)!", w, w, 0L)
                }
                pScore == dScore -> {
                    BjOutcome("Push ($pScore)! $bet chips returned.", bet, 0L, 0L)
                }
                else -> {
                    BjOutcome("Dealer wins ($dScore vs $pScore).", 0L, 0L, bet)
                }
            }

            val statusLabel = when {
                won > 0L -> "WIN"
                lost > 0L -> "LOSS"
                else -> "PUSH"
            }
            val logEntry = newProfitEntry("Blackjack 21", bet, payout, statusLabel, "Player $pScore vs Dealer $dScore")
            updateAndPersist { current ->
                current.copy(
                    bjDealerHand = dHand,
                    bjGameState = BjGameState.ROUND_OVER,
                    chipBalance = current.chipBalance + payout,
                    totalWon = current.totalWon + won,
                    totalLost = current.totalLost + lost,
                    biggestWin = maxOf(current.biggestWin, payout),
                    gamesPlayed = current.gamesPlayed + 1,
                    profitLogs = (listOf(logEntry) + current.profitLogs).take(100),
                    bjResultText = resultText,
                    message = resultText,
                )
            }
        }
    }

    // --- ROULETTE LOGIC ---
    private val redNumbers = setOf(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36)

    fun colorForRouletteNumber(num: Int): RouletteColor = when {
        num == 0 -> RouletteColor.GREEN
        num in redNumbers -> RouletteColor.RED
        else -> RouletteColor.BLACK
    }

    fun setRouletteBet(type: RouletteBetType, number: Int = _state.value.rouletteBetNumber) {
        _state.value = _state.value.copy(
            rouletteBetType = type,
            rouletteBetNumber = number.coerceIn(0, 36),
        )
    }

    fun setRouletteStraightNumber(number: Int) {
        _state.value = _state.value.copy(
            rouletteBetType = RouletteBetType.STRAIGHT,
            rouletteBetNumber = number.coerceIn(0, 36),
        )
    }

    fun spinRoulette() {
        val bet = _state.value.currentBet
        if (_state.value.isSpinningWheel) return
        if (_state.value.chipBalance < bet) {
            _state.value = _state.value.copy(
                message = "Not enough chips for Roulette ($bet needed). Open Cashier for free chips.",
            )
            return
        }

        viewModelScope.launch {
            updateAndPersist {
                it.copy(
                    chipBalance = it.chipBalance - bet,
                    isSpinningWheel = true,
                    rouletteResultText = "Wheel spinning...",
                    message = "Spinning European Roulette wheel...",
                )
            }

            if (animStepMs > 0L) delay(animStepMs * 6L)

            val winningNum = random.nextInt(0, 37)
            val color = colorForRouletteNumber(winningNum)
            val isEven = winningNum > 0 && winningNum % 2 == 0
            val isOdd = winningNum > 0 && winningNum % 2 != 0

            val won = when (_state.value.rouletteBetType) {
                RouletteBetType.RED -> color == RouletteColor.RED
                RouletteBetType.BLACK -> color == RouletteColor.BLACK
                RouletteBetType.EVEN -> isEven
                RouletteBetType.ODD -> isOdd
                RouletteBetType.LOW_1_18 -> winningNum in 1..18
                RouletteBetType.HIGH_19_36 -> winningNum in 19..36
                RouletteBetType.STRAIGHT -> winningNum == _state.value.rouletteBetNumber
            }

            val multiplier = if (_state.value.rouletteBetType == RouletteBetType.STRAIGHT) 36L else 2L
            val payout = if (won) bet * multiplier else 0L
            val colorLabel = when (color) {
                RouletteColor.GREEN -> "Green 0"
                RouletteColor.RED -> "Red $winningNum"
                RouletteColor.BLACK -> "Black $winningNum"
            }
            val resText = if (won) {
                "$colorLabel — Won $payout chips!"
            } else {
                "$colorLabel — No match this spin."
            }

            val logEntry = newProfitEntry(
                game = "Roulette",
                bet = bet,
                payout = payout,
                status = if (won) "WIN" else "LOSS",
                notes = "$colorLabel • Bet ${_state.value.rouletteBetType.label}",
            )
            updateAndPersist { current ->
                current.copy(
                    rouletteWinningNumber = winningNum,
                    rouletteWinningColor = color,
                    recentRouletteNumbers = (listOf(winningNum) + current.recentRouletteNumbers).take(8),
                    isSpinningWheel = false,
                    chipBalance = current.chipBalance + payout,
                    totalWon = current.totalWon + payout,
                    totalLost = current.totalLost + if (!won) bet else 0L,
                    biggestWin = maxOf(current.biggestWin, payout),
                    gamesPlayed = current.gamesPlayed + 1,
                    profitLogs = (listOf(logEntry) + current.profitLogs).take(100),
                    rouletteResultText = resText,
                    message = resText,
                )
            }
        }
    }

    // --- DICE LOGIC ---
    fun setDiceGuess(guess: DiceGuess) {
        _state.value = _state.value.copy(diceGuess = guess)
    }

    fun rollDice() {
        val bet = _state.value.currentBet
        if (_state.value.isRollingDice) return
        if (_state.value.chipBalance < bet) {
            _state.value = _state.value.copy(
                message = "Not enough chips for Dice ($bet needed). Open Cashier for free chips.",
            )
            return
        }

        viewModelScope.launch {
            updateAndPersist {
                it.copy(
                    chipBalance = it.chipBalance - bet,
                    isRollingDice = true,
                    diceResultText = "Rolling dice...",
                    message = "Rolling the dice...",
                )
            }

            if (animStepMs > 0L) {
                repeat(4) {
                    delay(animStepMs)
                    _state.value = _state.value.copy(
                        dice1 = random.nextInt(1, 7),
                        dice2 = random.nextInt(1, 7),
                    )
                }
            }

            val d1 = random.nextInt(1, 7)
            val d2 = random.nextInt(1, 7)
            val sum = d1 + d2

            val won = when (_state.value.diceGuess) {
                DiceGuess.LOW -> sum in 2..6
                DiceGuess.HIGH -> sum in 8..12
                DiceGuess.SEVEN -> sum == 7
                DiceGuess.DOUBLES -> d1 == d2
            }

            val multiplier = when (_state.value.diceGuess) {
                DiceGuess.SEVEN, DiceGuess.DOUBLES -> 5L
                DiceGuess.LOW, DiceGuess.HIGH -> 2L
            }
            val payout = if (won) bet * multiplier else 0L
            val resText = "Rolled $d1 + $d2 = $sum. " +
                if (won) "Won $payout chips!" else "Lost $bet chips."

            val logEntry = newProfitEntry(
                game = "Lucky Dice",
                bet = bet,
                payout = payout,
                status = if (won) "WIN" else "LOSS",
                notes = "Rolled $d1+$d2=$sum • Guess ${_state.value.diceGuess.label}",
            )
            updateAndPersist { current ->
                current.copy(
                    dice1 = d1,
                    dice2 = d2,
                    isRollingDice = false,
                    chipBalance = current.chipBalance + payout,
                    totalWon = current.totalWon + payout,
                    totalLost = current.totalLost + if (!won) bet else 0L,
                    biggestWin = maxOf(current.biggestWin, payout),
                    gamesPlayed = current.gamesPlayed + 1,
                    profitLogs = (listOf(logEntry) + current.profitLogs).take(100),
                    diceResultText = resText,
                    message = resText,
                )
            }
        }
    }

    class Factory(
        private val chipStore: CasinoChipStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CasinoViewModel(chipStore = chipStore) as T
        }
    }
}

private data class BjOutcome(
    val text: String,
    val payout: Long,
    val won: Long,
    val lost: Long,
)
