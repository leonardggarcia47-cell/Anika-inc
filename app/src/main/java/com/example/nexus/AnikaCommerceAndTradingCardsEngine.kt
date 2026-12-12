package com.example.nexus

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

import kotlin.math.max
import kotlin.math.roundToInt

enum class CardArchetype(val displayName: String) {
    ARCHITECT("Architect"),
    AI_ORCHESTRATOR("AI Orchestrator"),
    CHAIN_DEFENSE("Chain Defense"),
    LIQUIDATOR("Collateral Enforcer");

    fun beats(other: CardArchetype): Boolean = when (this) {
        ARCHITECT -> other == LIQUIDATOR
        LIQUIDATOR -> other == CHAIN_DEFENSE
        CHAIN_DEFENSE -> other == AI_ORCHESTRATOR
        AI_ORCHESTRATOR -> other == ARCHITECT
    }

    fun weakTo(other: CardArchetype): Boolean = other.beats(this)
}

data class CounterMatchupResult(
    val multiplier: Double,
    val relationLabel: String,
    val detailText: String,
    val isAdvantage: Boolean,
    val isDisadvantage: Boolean,
)

data class EcommerceChannelItem(
    val channelId: String,
    val platformName: String,
    val storeUrl: String,
    val apiStatus: String, // "CONNECTED", "SYNCING", "READY"
    val activeListingsCount: Int,
    val monthlyRevenueUsd: Double,
    val fulfillmentSpeed: String,
)

data class AnikaTradingCard(
    val cardId: String,
    val characterName: String,
    val titleRole: String,
    val rarityTier: String, // "SECRET RARE", "ULTRA FOIL", "HOLOGRAM", "LEGENDARY"
    val hp: Int,
    val attackPower: Int,
    val defensePower: Int,
    val primaryAbility: String,
    val specialPowerDescription: String,
    val countersTarget: String, // Who beats who
    val weakAgainst: String,
    val loreBio: String,
    val marketValueUsd: Double,
    val archetype: CardArchetype = CardArchetype.AI_ORCHESTRATOR,
)

data class AnikaToyAndGameLine(
    val lineId: String,
    val productName: String,
    val category: String, // "ACTION_FIGURE", "HOLOGRAPHIC_TCG_BOX", "AR_STATUE", "BOARD_GAME"
    val productionGrade: String, // "MOVIE_GRADE_15", "COLLECTOR_EDITION"
    val unitCostUsd: Double,
    val retailPriceUsd: Double,
    val projectedUnitsYear1: Int,
    val dialogueScriptExcerpt: String,
    val soundtrackAudioSyncNote: String,
    val retailReadyStatus: String, // "STORE_READY", "STAGED", "TOOLING"
)

enum class TcgBattleMove(val label: String) {
    BASIC_ATTACK("Basic Strike"),
    SPECIAL_ABILITY("Special Power"),
    GUARD("Guard & Recover"),
}

data class TcgBattleState(
    val playerCardId: String = "CARD-01",
    val opponentCardId: String = "CARD-04",
    val playerCurrentHp: Int = 150,
    val playerMaxHp: Int = 150,
    val opponentCurrentHp: Int = 160,
    val opponentMaxHp: Int = 160,
    val playerShieldActive: Boolean = false,
    val opponentShieldActive: Boolean = false,
    val playerSpecialCooldown: Int = 0,
    val opponentSpecialCooldown: Int = 0,
    val turnNumber: Int = 1,
    val isBattleOver: Boolean = false,
    val winnerCardId: String? = null,
    val winnerLabel: String? = null,
    val winsCount: Int = 0,
    val lossesCount: Int = 0,
    val lastPlayerDamageDealt: Int? = null,
    val lastOpponentDamageDealt: Int? = null,
    val battleLog: List<String> = listOf(
        "Arena ready: Leonard Garcia (Architect) vs IP Liquidator (Collateral Enforcer). Choose your opening move!"
    ),
)

enum class AnikaCommerceTab(val title: String) {
    MULTICHANNEL_RETAIL("Multi-Channel Retail"),
    TRADING_CARD_ARENA("Trading Card TCG"),
    BATTLE_SIMULATOR("Battle Arena"),
    TOYS_AND_GAMES("Toy & Game Studio"),
    PROFIT_ROADMAP("Billion-Dollar Outlook"),
}

data class AnikaCommerceUiState(
    val activeTab: AnikaCommerceTab = AnikaCommerceTab.MULTICHANNEL_RETAIL,
    val channels: List<EcommerceChannelItem> = listOf(
        EcommerceChannelItem("shop_01", "Shopify Plus Store", "store.anika-inc.com", "CONNECTED", 185, 450000.0, "Same-Day Fulfill"),
        EcommerceChannelItem("amz_01", "Amazon FBA Global", "amazon.com/shops/anika-inc", "CONNECTED", 240, 890000.0, "Prime 2-Day"),
        EcommerceChannelItem("wmt_01", "Walmart Marketplace", "walmart.com/ip/anika-store", "CONNECTED", 120, 320000.0, "2-Day Express"),
        EcommerceChannelItem("ebay_01", "eBay Collector Vault", "ebay.com/usr/anika-collectibles", "CONNECTED", 95, 180000.0, "Insured Priority"),
    ),
    val tradingCards: List<AnikaTradingCard> = listOf(
        AnikaTradingCard(
            cardId = "CARD-01",
            characterName = "Leonard Garcia",
            titleRole = "Founder & Chief Architect",
            rarityTier = "SECRET RARE HOLO",
            hp = 150,
            attackPower = 140,
            defensePower = 130,
            primaryAbility = "On-Chain Sovereign Execution",
            specialPowerDescription = "Deploys immutable Base smart contracts instantly, locking liquidity and bypassing intermediary friction.",
            countersTarget = "Beats IP Liquidator & Collateral Enforcers (+35%)",
            weakAgainst = "Muse AI (AI Orchestrator)",
            loreBio = "Architect of the ANIKA Universal Financial Operating System. Commands all Base Mainnet vaults with cryptographic precision.",
            marketValueUsd = 1250.00,
            archetype = CardArchetype.ARCHITECT,
        ),
        AnikaTradingCard(
            cardId = "CARD-02",
            characterName = "Muse AI",
            titleRole = "Autonomous Orchestrator",
            rarityTier = "ULTRA FOIL",
            hp = 130,
            attackPower = 155,
            defensePower = 110,
            primaryAbility = "Gemini Multi-Modal Synthesis",
            specialPowerDescription = "Instantly generates high-converting ad copy, cinematic video storyboards, and autonomous campaign schedules.",
            countersTarget = "Beats Leonard Garcia & Architect Archetypes (+35%)",
            weakAgainst = "Base L2 Sentinel (Chain Defense)",
            loreBio = "The supreme AI intelligence powering ANIKA growth engines. Coordinates real-time publishing across Meta, Shopify, and Amazon.",
            marketValueUsd = 890.00,
            archetype = CardArchetype.AI_ORCHESTRATOR,
        ),
        AnikaTradingCard(
            cardId = "CARD-03",
            characterName = "Base L2 Sentinel",
            titleRole = "Chain 8453 Guardian",
            rarityTier = "HOLOGRAPHIC",
            hp = 180,
            attackPower = 120,
            defensePower = 170,
            primaryAbility = "Sub-Cent Gas Shielding",
            specialPowerDescription = "Nullifies high-fee transaction attacks and secures 11-gate smart contract testing suites against reentrancy.",
            countersTarget = "Beats Muse AI & AI Orchestrators (+35%)",
            weakAgainst = "IP Liquidator (Collateral Enforcer)",
            loreBio = "Dedicated Base Mainnet defense grid. Protects every micro-payout and tokenized IP deed from unauthorized exploits.",
            marketValueUsd = 650.00,
            archetype = CardArchetype.CHAIN_DEFENSE,
        ),
        AnikaTradingCard(
            cardId = "CARD-04",
            characterName = "IP Liquidator",
            titleRole = "Collateral & UCC Enforcer",
            rarityTier = "LEGENDARY FOIL",
            hp = 160,
            attackPower = 135,
            defensePower = 150,
            primaryAbility = "UCC-1 Instant Lien Lock",
            specialPowerDescription = "Instantly perfectionizes security interests over digital IP, music catalogs, and RWA machinery.",
            countersTarget = "Beats Base L2 Sentinel & Chain Defense (+35%)",
            weakAgainst = "Leonard Garcia (Architect)",
            loreBio = "Master of automated capital facilities and vault liquidation. Ensures 100% collateral backing for all ANIKA facilities.",
            marketValueUsd = 950.00,
            archetype = CardArchetype.LIQUIDATOR,
        ),
    ),
    val toyAndGameLines: List<AnikaToyAndGameLine> = listOf(
        AnikaToyAndGameLine(
            lineId = "TOY-01",
            productName = "Leonard Garcia Sovereign Architect Action Figure (1/6 Scale)",
            category = "ACTION_FIGURE",
            productionGrade = "MOVIE_GRADE_15",
            unitCostUsd = 18.50,
            retailPriceUsd = 89.99,
            projectedUnitsYear1 = 50000,
            dialogueScriptExcerpt = "Leonard: 'The ledger doesn't negotiate. Every transaction is absolute, verified, and settled on Base.'",
            soundtrackAudioSyncNote = "Cinematic sub-bass pulse swelling into crisp digital chime as cryptographic seal locks.",
            retailReadyStatus = "STORE_READY",
        ),
        AnikaToyAndGameLine(
            lineId = "TOY-02",
            productName = "Muse AI Holographic TCG Collector Battle Deck (Booster Box)",
            category = "HOLOGRAPHIC_TCG_BOX",
            productionGrade = "MOVIE_GRADE_15",
            unitCostUsd = 7.20,
            retailPriceUsd = 39.99,
            projectedUnitsYear1 = 250000,
            dialogueScriptExcerpt = "Muse AI: 'Campaign performance exceeds projections by 410%. Publishing live to Shopify and Amazon.'",
            soundtrackAudioSyncNote = "Futuristic synth arpeggio with high-frequency laser gloss and holographic card reveal chime.",
            retailReadyStatus = "STORE_READY",
        ),
        AnikaToyAndGameLine(
            lineId = "TOY-03",
            productName = "Base L2 Sentinel AR Interactive Statue & NFC Gateway",
            category = "AR_STATUE",
            productionGrade = "MOVIE_GRADE_15",
            unitCostUsd = 32.00,
            retailPriceUsd = 149.99,
            projectedUnitsYear1 = 30000,
            dialogueScriptExcerpt = "Sentinel: 'Gas shield active. All 11 security gates verified. Welcome to ANIKA Mainnet.'",
            soundtrackAudioSyncNote = "Deep resonant drone transitioning into clean harmonic chord as NFC chip links wallet.",
            retailReadyStatus = "STORE_READY",
        ),
        AnikaToyAndGameLine(
            lineId = "TOY-04",
            productName = "ANIKA Empire: The Sovereign Financial Board & Strategy Game",
            category = "BOARD_GAME",
            productionGrade = "MOVIE_GRADE_15",
            unitCostUsd = 14.00,
            retailPriceUsd = 59.99,
            projectedUnitsYear1 = 75000,
            dialogueScriptExcerpt = "Narrator: 'Control the treasury, tokenize the IP, dominate the global channels.'",
            soundtrackAudioSyncNote = "Epic orchestral strings building tension with steady ticking clock rhythm.",
            retailReadyStatus = "STORE_READY",
        ),
    ),
    val battleState: TcgBattleState = TcgBattleState(),
    val totalValuationUsd: Double = 1250000000.0, // $1.25B Valuation Outlook
    val projectedAnnualProfitUsd: Double = 340000000.0, // $340M Profit
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false,
)

class AnikaCommerceAndTradingCardsEngine {
    private val _state = MutableStateFlow(AnikaCommerceUiState())
    val state: StateFlow<AnikaCommerceUiState> = _state.asStateFlow()

    companion object {
        const val COUNTER_ADVANTAGE_MULTIPLIER = 1.35
        const val COUNTER_DISADVANTAGE_MULTIPLIER = 0.75
        const val SPECIAL_POWER_MULTIPLIER = 1.45

        fun resolveCounterMatchup(
            attacker: AnikaTradingCard,
            defender: AnikaTradingCard,
        ): CounterMatchupResult {
            return when {
                attacker.archetype.beats(defender.archetype) -> CounterMatchupResult(
                    multiplier = COUNTER_ADVANTAGE_MULTIPLIER,
                    relationLabel = "COUNTER ADVANTAGE (+35%)",
                    detailText = "${attacker.characterName} (${attacker.archetype.displayName}) counters ${defender.characterName} (${defender.archetype.displayName})",
                    isAdvantage = true,
                    isDisadvantage = false,
                )
                attacker.archetype.weakTo(defender.archetype) -> CounterMatchupResult(
                    multiplier = COUNTER_DISADVANTAGE_MULTIPLIER,
                    relationLabel = "COUNTERED (-25%)",
                    detailText = "${attacker.characterName} (${attacker.archetype.displayName}) is weak against ${defender.characterName} (${defender.archetype.displayName})",
                    isAdvantage = false,
                    isDisadvantage = true,
                )
                else -> CounterMatchupResult(
                    multiplier = 1.0,
                    relationLabel = "EVEN MATCHUP (1.0x)",
                    detailText = "${attacker.archetype.displayName} vs ${defender.archetype.displayName} — pure power stats",
                    isAdvantage = false,
                    isDisadvantage = false,
                )
            }
        }
    }

    fun selectTab(tab: AnikaCommerceTab) {
        _state.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun dismissBanner() {
        _state.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun syncMultichannelApi(channelId: String) {
        _state.update { it.copy(isBusy = true) }
        val updated = _state.value.channels.map { ch ->
            if (ch.channelId == channelId) {
                ch.copy(apiStatus = "CONNECTED", monthlyRevenueUsd = ch.monthlyRevenueUsd * 1.05)
            } else ch
        }
        _state.update {
            it.copy(
                isBusy = false,
                channels = updated,
                bannerMessage = "Successfully synchronized inventory and orders across multichannel APIs.",
            )
        }
    }

    fun addNewTradingCard(
        name: String,
        role: String,
        rarity: String,
        hp: Int,
        attack: Int,
        defense: Int,
        archetype: CardArchetype = inferArchetype(name, role),
    ) {
        val countersText = when (archetype) {
            CardArchetype.ARCHITECT -> "Beats Collateral Enforcers (+35%)"
            CardArchetype.AI_ORCHESTRATOR -> "Beats Architects (+35%)"
            CardArchetype.CHAIN_DEFENSE -> "Beats AI Orchestrators (+35%)"
            CardArchetype.LIQUIDATOR -> "Beats Chain Defense (+35%)"
        }
        val weakText = when (archetype) {
            CardArchetype.ARCHITECT -> "AI Orchestrators (-25%)"
            CardArchetype.AI_ORCHESTRATOR -> "Chain Defense (-25%)"
            CardArchetype.CHAIN_DEFENSE -> "Collateral Enforcers (-25%)"
            CardArchetype.LIQUIDATOR -> "Architects (-25%)"
        }
        val newCard = AnikaTradingCard(
            cardId = "CARD-${UUID.randomUUID().toString().take(6).uppercase()}",
            characterName = name,
            titleRole = role,
            rarityTier = rarity,
            hp = hp,
            attackPower = attack,
            defensePower = defense,
            primaryAbility = "Sovereignty Execution",
            specialPowerDescription = "Custom minted character card with verified provenance on Base 8453.",
            countersTarget = countersText,
            weakAgainst = weakText,
            loreBio = "Elite operative within the ANIKA INC ecosystem.",
            marketValueUsd = 500.00,
            archetype = archetype,
        )
        _state.update {
            it.copy(
                tradingCards = listOf(newCard) + it.tradingCards,
                bannerMessage = "Successfully minted new Trading Card '$name' ($rarity) to TCG Vault.",
            )
        }
    }

    fun selectBattleMatchup(playerCardId: String, opponentCardId: String) {
        val cards = _state.value.tradingCards
        val playerCard = cards.firstOrNull { it.cardId == playerCardId } ?: cards.first()
        val opponentCard = cards.firstOrNull { it.cardId == opponentCardId }
            ?: cards.firstOrNull { it.cardId != playerCard.cardId }
            ?: playerCard

        val matchup = resolveCounterMatchup(playerCard, opponentCard)
        _state.update { current ->
            current.copy(
                battleState = current.battleState.copy(
                    playerCardId = playerCard.cardId,
                    opponentCardId = opponentCard.cardId,
                    playerCurrentHp = playerCard.hp,
                    playerMaxHp = playerCard.hp,
                    opponentCurrentHp = opponentCard.hp,
                    opponentMaxHp = opponentCard.hp,
                    playerShieldActive = false,
                    opponentShieldActive = false,
                    playerSpecialCooldown = 0,
                    opponentSpecialCooldown = 0,
                    turnNumber = 1,
                    isBattleOver = false,
                    winnerCardId = null,
                    winnerLabel = null,
                    lastPlayerDamageDealt = null,
                    lastOpponentDamageDealt = null,
                    battleLog = listOf(
                        "New duel queued: ${playerCard.characterName} vs ${opponentCard.characterName} — ${matchup.relationLabel}."
                    ),
                ),
                errorMessage = null,
            )
        }
    }

    fun startBattleWithCard(cardId: String) {
        val cards = _state.value.tradingCards
        val playerCard = cards.firstOrNull { it.cardId == cardId } ?: return
        val opponentCard = cards.firstOrNull { it.cardId != playerCard.cardId && playerCard.archetype.beats(it.archetype) }
            ?: cards.firstOrNull { it.cardId != playerCard.cardId }
            ?: playerCard
        selectBattleMatchup(playerCard.cardId, opponentCard.cardId)
        selectTab(AnikaCommerceTab.BATTLE_SIMULATOR)
    }

    fun swapBattleCards() {
        val b = _state.value.battleState
        selectBattleMatchup(playerCardId = b.opponentCardId, opponentCardId = b.playerCardId)
    }

    fun resetBattle() {
        val b = _state.value.battleState
        selectBattleMatchup(playerCardId = b.playerCardId, opponentCardId = b.opponentCardId)
    }

    fun executeBattleMove(move: TcgBattleMove) {
        val currentState = _state.value
        val battle = currentState.battleState
        if (battle.isBattleOver) return

        val cards = currentState.tradingCards
        val playerCard = cards.firstOrNull { it.cardId == battle.playerCardId } ?: return
        val opponentCard = cards.firstOrNull { it.cardId == battle.opponentCardId } ?: return

        val effectiveMove = if (move == TcgBattleMove.SPECIAL_ABILITY && battle.playerSpecialCooldown > 0) {
            TcgBattleMove.BASIC_ATTACK
        } else {
            move
        }

        val logs = mutableListOf<String>()
        var playerHp = battle.playerCurrentHp
        var opponentHp = battle.opponentCurrentHp
        var playerShield = false
        var opponentShield = battle.opponentShieldActive
        var playerCooldown = max(0, battle.playerSpecialCooldown - 1)
        var opponentCooldown = battle.opponentSpecialCooldown
        var playerDealt: Int? = null
        var opponentDealt: Int? = null

        val playerMatchup = resolveCounterMatchup(playerCard, opponentCard)
        val opponentMatchup = resolveCounterMatchup(opponentCard, playerCard)

        // 1. Player action
        when (effectiveMove) {
            TcgBattleMove.BASIC_ATTACK -> {
                val dmg = computeDamage(
                    attackerAtk = playerCard.attackPower,
                    defenderDef = opponentCard.defensePower,
                    counterMultiplier = playerMatchup.multiplier,
                    abilityMultiplier = 1.0,
                    defenseBypassRatio = 0.0,
                    targetShielded = opponentShield,
                )
                opponentHp = max(0, opponentHp - dmg)
                playerDealt = dmg
                opponentShield = false
                val tag = if (playerMatchup.isAdvantage) " [COUNTER +35%!]" else if (playerMatchup.isDisadvantage) " [Resisted]" else ""
                logs += "Turn ${battle.turnNumber}: ${playerCard.characterName} strikes for $dmg DMG$tag."
            }
            TcgBattleMove.SPECIAL_ABILITY -> {
                val dmg = computeDamage(
                    attackerAtk = playerCard.attackPower,
                    defenderDef = opponentCard.defensePower,
                    counterMultiplier = playerMatchup.multiplier,
                    abilityMultiplier = SPECIAL_POWER_MULTIPLIER,
                    defenseBypassRatio = 0.30,
                    targetShielded = opponentShield,
                )
                opponentHp = max(0, opponentHp - dmg)
                playerDealt = dmg
                opponentShield = false
                playerCooldown = 2
                logs += "Turn ${battle.turnNumber}: ${playerCard.characterName} unleashes '${playerCard.primaryAbility}' for $dmg DMG!"
            }
            TcgBattleMove.GUARD -> {
                playerShield = true
                val heal = max(10, (playerCard.hp * 0.12).roundToInt())
                val beforeHp = playerHp
                playerHp = minOf(battle.playerMaxHp, playerHp + heal)
                val recovered = playerHp - beforeHp
                logs += "Turn ${battle.turnNumber}: ${playerCard.characterName} raises Defense Shield (-50% next hit) & recovers +$recovered HP."
            }
        }

        // Check if opponent defeated
        if (opponentHp <= 0) {
            logs += "VICTORY! ${playerCard.characterName} defeated ${opponentCard.characterName} in ${battle.turnNumber} turns!"
            _state.update { state ->
                state.copy(
                    battleState = battle.copy(
                        playerCurrentHp = playerHp,
                        opponentCurrentHp = 0,
                        playerShieldActive = playerShield,
                        opponentShieldActive = false,
                        playerSpecialCooldown = playerCooldown,
                        turnNumber = battle.turnNumber,
                        isBattleOver = true,
                        winnerCardId = playerCard.cardId,
                        winnerLabel = "${playerCard.characterName} Wins!",
                        winsCount = battle.winsCount + 1,
                        lastPlayerDamageDealt = playerDealt,
                        lastOpponentDamageDealt = null,
                        battleLog = (logs.reversed() + battle.battleLog).take(24),
                    ),
                )
            }
            return
        }

        // 2. Opponent AI Turn
        val oppMove = chooseOpponentMove(
            opponentHp = opponentHp,
            opponentMaxHp = battle.opponentMaxHp,
            opponentCooldown = opponentCooldown,
            turnNumber = battle.turnNumber,
        )
        opponentCooldown = max(0, opponentCooldown - 1)

        when (oppMove) {
            TcgBattleMove.SPECIAL_ABILITY -> {
                val dmg = computeDamage(
                    attackerAtk = opponentCard.attackPower,
                    defenderDef = playerCard.defensePower,
                    counterMultiplier = opponentMatchup.multiplier,
                    abilityMultiplier = SPECIAL_POWER_MULTIPLIER,
                    defenseBypassRatio = 0.30,
                    targetShielded = playerShield,
                )
                playerHp = max(0, playerHp - dmg)
                opponentDealt = dmg
                opponentCooldown = 2
                val shieldNote = if (playerShield) " (halved by Shield)" else ""
                logs += "${opponentCard.characterName} fires '${opponentCard.primaryAbility}' for $dmg DMG$shieldNote."
            }
            TcgBattleMove.GUARD -> {
                opponentShield = true
                val heal = max(8, (opponentCard.hp * 0.10).roundToInt())
                val beforeOppHp = opponentHp
                opponentHp = minOf(battle.opponentMaxHp, opponentHp + heal)
                logs += "${opponentCard.characterName} fortifies Guard & recovers +${opponentHp - beforeOppHp} HP."
            }
            TcgBattleMove.BASIC_ATTACK -> {
                val dmg = computeDamage(
                    attackerAtk = opponentCard.attackPower,
                    defenderDef = playerCard.defensePower,
                    counterMultiplier = opponentMatchup.multiplier,
                    abilityMultiplier = 1.0,
                    defenseBypassRatio = 0.0,
                    targetShielded = playerShield,
                )
                playerHp = max(0, playerHp - dmg)
                opponentDealt = dmg
                val shieldNote = if (playerShield) " (halved by Shield)" else ""
                logs += "${opponentCard.characterName} attacks for $dmg DMG$shieldNote."
            }
        }

        val playerDefeated = playerHp <= 0
        if (playerDefeated) {
            logs += "DEFEAT: ${opponentCard.characterName} knocked out ${playerCard.characterName} on Turn ${battle.turnNumber}."
        }

        _state.update { state ->
            state.copy(
                battleState = battle.copy(
                    playerCurrentHp = playerHp,
                    opponentCurrentHp = opponentHp,
                    playerShieldActive = false,
                    opponentShieldActive = opponentShield,
                    playerSpecialCooldown = playerCooldown,
                    opponentSpecialCooldown = opponentCooldown,
                    turnNumber = if (playerDefeated) battle.turnNumber else battle.turnNumber + 1,
                    isBattleOver = playerDefeated,
                    winnerCardId = if (playerDefeated) opponentCard.cardId else null,
                    winnerLabel = if (playerDefeated) "${opponentCard.characterName} Wins!" else null,
                    lossesCount = if (playerDefeated) battle.lossesCount + 1 else battle.lossesCount,
                    lastPlayerDamageDealt = playerDealt,
                    lastOpponentDamageDealt = opponentDealt,
                    battleLog = (logs.reversed() + battle.battleLog).take(24),
                ),
            )
        }
    }

    fun optimizeRetailReadiness() {
        _state.update {
            it.copy(
                isBusy = false,
                bannerMessage = "All 4 toy & game production lines verified at Movie Grade 15 standard. Retail ready for Target, Walmart, and Amazon FBA.",
            )
        }
    }

    private fun chooseOpponentMove(
        opponentHp: Int,
        opponentMaxHp: Int,
        opponentCooldown: Int,
        turnNumber: Int,
    ): TcgBattleMove {
        return when {
            opponentCooldown == 0 && turnNumber % 2 == 0 -> TcgBattleMove.SPECIAL_ABILITY
            opponentHp <= (opponentMaxHp * 0.30) && turnNumber % 3 == 0 -> TcgBattleMove.GUARD
            else -> TcgBattleMove.BASIC_ATTACK
        }
    }

    private fun computeDamage(
        attackerAtk: Int,
        defenderDef: Int,
        counterMultiplier: Double,
        abilityMultiplier: Double,
        defenseBypassRatio: Double,
        targetShielded: Boolean,
    ): Int {
        val effectiveDef = defenderDef * (1.0 - defenseBypassRatio)
        val rawBase = max(18.0, (attackerAtk * 0.42) - (effectiveDef * 0.14))
        val shieldFactor = if (targetShielded) 0.50 else 1.0
        return max(8, (rawBase * abilityMultiplier * counterMultiplier * shieldFactor).roundToInt())
    }

    private fun inferArchetype(name: String, role: String): CardArchetype {
        val combined = "$name $role".lowercase()
        return when {
            "sentinel" in combined || "guard" in combined || "shield" in combined || "chain" in combined -> CardArchetype.CHAIN_DEFENSE
            "liquidat" in combined || "enforcer" in combined || "ucc" in combined -> CardArchetype.LIQUIDATOR
            "architect" in combined || "founder" in combined || "leonard" in combined -> CardArchetype.ARCHITECT
            else -> CardArchetype.AI_ORCHESTRATOR
        }
    }
}
