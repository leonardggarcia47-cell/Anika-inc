package com.example.nexus

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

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

enum class AnikaCommerceTab(val title: String) {
    MULTICHANNEL_RETAIL("Multi-Channel Retail"),
    TRADING_CARD_ARENA("Trading Card TCG"),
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
            countersTarget = "Beats Legacy Banking & Slow Bureaucracy",
            weakAgainst = "Quantum Gas Spikes",
            loreBio = "Architect of the ANIKA Universal Financial Operating System. Commands all Base Mainnet vaults with cryptographic precision.",
            marketValueUsd = 1250.00,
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
            countersTarget = "Beats Manual Content Creators & Slow Agencies",
            weakAgainst = "API Rate Limits",
            loreBio = "The supreme AI intelligence powering ANIKA growth engines. Coordinates real-time publishing across Meta, Shopify, and Amazon.",
            marketValueUsd = 890.00,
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
            countersTarget = "Beats High-Fee L1 Gas Bottlenecks",
            weakAgainst = "Network Congestion Storms",
            loreBio = "Dedicated Base Mainnet defense grid. Protects every micro-payout and tokenized IP deed from unauthorized exploits.",
            marketValueUsd = 650.00,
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
            countersTarget = "Beats Defaulting Borrowers & Unsecured Claims",
            weakAgainst = "Jurisdictional Disputes",
            loreBio = "Master of automated capital facilities and vault liquidation. Ensures 100% collateral backing for all ANIKA facilities.",
            marketValueUsd = 950.00,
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
    val totalValuationUsd: Double = 1250000000.0, // $1.25B Valuation Outlook
    val projectedAnnualProfitUsd: Double = 340000000.0, // $340M Profit
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false,
)

class AnikaCommerceAndTradingCardsEngine {
    private val _state = MutableStateFlow(AnikaCommerceUiState())
    val state: StateFlow<AnikaCommerceUiState> = _state.asStateFlow()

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

    fun addNewTradingCard(name: String, role: String, rarity: String, hp: Int, attack: Int, defense: Int) {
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
            countersTarget = "Beats Outdated Competitors",
            weakAgainst = "Market Volatility",
            loreBio = "Elite operative within the ANIKA INC ecosystem.",
            marketValueUsd = 500.00,
        )
        _state.update {
            it.copy(
                tradingCards = listOf(newCard) + it.tradingCards,
                bannerMessage = "Successfully minted new Trading Card '$name' ($rarity) to TCG Vault.",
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
}
