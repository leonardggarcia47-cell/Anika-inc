package com.example.wallet

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

data class CheckoutItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String,
    val priceUsd: Double,
    val category: String, // "RWA", "TOKEN", "HARDWARE", "DIGITAL_GOOD"
    val seller: String = "Anika Incorporated",
    val merchantAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    val productUrl: String? = null,
    val imageUrl: String? = null,
)

data class CartLineItem(
    val item: CheckoutItem,
    val quantity: Int = 1,
) {
    val lineTotalUsd: Double get() = item.priceUsd * quantity
}

data class CheckoutOrderReceipt(
    val orderId: String = "ord-${UUID.randomUUID().toString().take(10)}",
    val itemName: String,
    val itemCount: Int,
    val totalUsd: Double,
    val paymentMethod: String, // "Base Wallet (USDC/ETH)", "Coinbase Pay", "Google Pay"
    val shippingRecipient: String,
    val shippingAddress: String,
    val txHash: String,
    val externalRailUrl: String? = null,
    val status: String,
    val timestampUtc: String,
)

data class MarketplacePostedProduct(
    val id: String,
    val item: CheckoutItem,
    val postingStatus: String = "POSTED_LIVE",
    val sourceMarketplace: String = "Anika Store",
    val postedAtUtc: String = "2026-12-03 UTC",
    val hubCategory: String = "ONCHAIN_IP",
    val tags: List<String> = emptyList(),
    val isAnikaOfficial: Boolean = true,
    val isLinkedToAnikaHub: Boolean = false,
    val isQueuedForSocial: Boolean = false,
    val isStagedInIpLedger: Boolean = false,
) {
    val advisoryLtvPercent: Int
        get() = when (item.category) {
            "TOKEN" -> 65
            "DIGITAL_GOOD" -> 45
            "MUSIC_MASTERS" -> 40
            else -> 25
        }

    val advisoryCapacityUsd: Double
        get() = item.priceUsd * (advisoryLtvPercent / 100.0)
}

data class MarketplaceUiState(
    val searchQuery: String = "",
    val selectedCategory: String = "ALL",
    val selectedSource: String = "ALL",
    val onlyAnikaOfficial: Boolean = false,
    val postedProducts: List<MarketplacePostedProduct> = AnikaOnlineCatalog.defaultPostedProducts(),
    val lastAnikaSyncSummary: String? = null,
    val isSyncingAnika: Boolean = false,
) {
    fun filteredProducts(): List<MarketplacePostedProduct> {
        val q = searchQuery.trim().lowercase()
        return postedProducts.filter { product ->
            val matchesCategory = selectedCategory == "ALL" || product.item.category == selectedCategory
            val matchesSource = selectedSource == "ALL" || product.sourceMarketplace == selectedSource
            val matchesOfficial = !onlyAnikaOfficial || product.isAnikaOfficial
            val matchesQuery = q.isEmpty() ||
                product.item.title.lowercase().contains(q) ||
                product.item.subtitle.lowercase().contains(q) ||
                product.item.seller.lowercase().contains(q) ||
                product.sourceMarketplace.lowercase().contains(q) ||
                product.tags.any { it.lowercase().contains(q) }
            matchesCategory && matchesSource && matchesOfficial && matchesQuery
        }
    }

    val totalAdvisoryCapacityUsd: Double
        get() = postedProducts.sumOf { it.advisoryCapacityUsd }
}

object AnikaOnlineCatalog {
    val categories = listOf(
        "ALL",
        "MUSIC_MASTERS",
        "VISUAL_WORLDS",
        "RWA",
        "TOKEN",
        "HARDWARE",
        "DIGITAL_GOOD",
    )

    val sources = listOf(
        "ALL",
        "Anika Store",
        "Strade Base 8453",
        "Suno & Music Posters",
        "Visual Worlds Vault",
        "Bellevue RWA",
    )

    fun defaultPostedProducts(): List<MarketplacePostedProduct> = listOf(
        MarketplacePostedProduct(
            id = "item-anika-token",
            item = CheckoutItem(
                id = "item-anika-token",
                title = "10,000 \$ANIKA Utility Tokens",
                subtitle = "Base Mainnet ERC-20 instant treasury settlement",
                priceUsd = 250.0,
                category = "TOKEN",
                seller = "Anika Base Protocol",
                merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                productUrl = "https://basescan.org/address/${LeonardGarciaRegistry.VALIDATOR_ADDRESS}",
            ),
            postingStatus = "ANIKA_VERIFIED",
            sourceMarketplace = "Anika Store",
            postedAtUtc = "2026-12-03 00:00 UTC",
            hubCategory = "ONCHAIN_IP",
            tags = listOf("Base 8453", "ANIKA", "Token"),
            isAnikaOfficial = true,
            isLinkedToAnikaHub = true,
        ),
        MarketplacePostedProduct(
            id = "prod-feazer-burn",
            item = CheckoutItem(
                id = "prod-feazer-burn",
                title = "feazer burn — Master & Reels Drop",
                subtitle = "Release-ready @anikainc Suno track with full-length production video & stem pack",
                priceUsd = 29.0,
                category = "MUSIC_MASTERS",
                seller = "Anika Music Distribution (JumpStr)",
                merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                productUrl = "https://suno.com/@anikainc",
            ),
            postingStatus = "STRADE_DROP",
            sourceMarketplace = "Suno & Music Posters",
            postedAtUtc = "2026-12-03 01:15 UTC",
            hubCategory = "SOUND_CATALOG",
            tags = listOf("feazer burn", "Suno", "Reels", "Music"),
            isAnikaOfficial = true,
            isQueuedForSocial = true,
        ),
        MarketplacePostedProduct(
            id = "prod-one-time",
            item = CheckoutItem(
                id = "prod-one-time",
                title = "one time — Strade Release & Stem Pack",
                subtitle = "Official Garcia Sounds single + Strade / RouteNote distribution pass",
                priceUsd = 35.0,
                category = "MUSIC_MASTERS",
                seller = "Garcia Sounds / Strade",
                merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                productUrl = "https://garciaaudit.org",
            ),
            postingStatus = "POSTED_LIVE",
            sourceMarketplace = "Strade Base 8453",
            postedAtUtc = "2026-12-03 01:30 UTC",
            hubCategory = "SOUND_CATALOG",
            tags = listOf("one time", "Strade", "RouteNote", "432 Hz"),
            isAnikaOfficial = true,
            isQueuedForSocial = true,
        ),
        MarketplacePostedProduct(
            id = "prod-purple-monster",
            item = CheckoutItem(
                id = "prod-purple-monster",
                title = "Purple Monster Chronicles Collector Pass",
                subtitle = "Anika Inc animated universe lore edition + onchain collector deed",
                priceUsd = 120.0,
                category = "VISUAL_WORLDS",
                seller = "Anika Incorporated",
                merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                productUrl = "https://basescan.org/address/${LeonardGarciaRegistry.VALIDATOR_ADDRESS}",
            ),
            postingStatus = "ANIKA_VERIFIED",
            sourceMarketplace = "Visual Worlds Vault",
            postedAtUtc = "2026-12-03 02:00 UTC",
            hubCategory = "VISUAL_WORLDS",
            tags = listOf("Purple Monster", "Visual Worlds", "Anika Inc"),
            isAnikaOfficial = true,
        ),
        MarketplacePostedProduct(
            id = "item-studio-monitor",
            item = CheckoutItem(
                id = "item-studio-monitor",
                title = "Anika 432 Hz Studio Reference DAC",
                subtitle = "Lossless portable DAC tuned for Android & spatial audio",
                priceUsd = 189.0,
                category = "HARDWARE",
                seller = "Garcia Acoustics • Seattle WA",
                merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            ),
            postingStatus = "POSTED_LIVE",
            sourceMarketplace = "Anika Store",
            postedAtUtc = "2026-12-02 18:45 UTC",
            hubCategory = "SOUND_CATALOG",
            tags = listOf("432 Hz", "DAC", "Hardware", "Audio"),
            isAnikaOfficial = true,
        ),
        MarketplacePostedProduct(
            id = "item-vinyl",
            item = CheckoutItem(
                id = "item-vinyl",
                title = "Leonard Garcia '432 Hz Sonic Citadel' Vinyl",
                subtitle = "Limited edition 180g LP + Base Mainnet ownership deed",
                priceUsd = 75.0,
                category = "DIGITAL_GOOD",
                seller = "Anika Music Merch",
                merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            ),
            postingStatus = "POSTED_LIVE",
            sourceMarketplace = "Anika Store",
            postedAtUtc = "2026-12-02 16:00 UTC",
            hubCategory = "SOUND_CATALOG",
            tags = listOf("Vinyl", "432 Hz", "Citadel"),
            isAnikaOfficial = true,
        ),
        MarketplacePostedProduct(
            id = "item-ip-license",
            item = CheckoutItem(
                id = "item-ip-license",
                title = "Base IP Architecture Commercial License",
                subtitle = "Multi-tier streaming synchronization & stem rights",
                priceUsd = 499.0,
                category = "DIGITAL_GOOD",
                seller = "Anika IP Vault",
                merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            ),
            postingStatus = "ANIKA_VERIFIED",
            sourceMarketplace = "Strade Base 8453",
            postedAtUtc = "2026-12-02 14:20 UTC",
            hubCategory = "ONCHAIN_IP",
            tags = listOf("IP", "License", "Stems"),
            isAnikaOfficial = true,
        ),
        MarketplacePostedProduct(
            id = "item-lambo",
            item = CheckoutItem(
                id = "item-lambo",
                title = "Bellevue Lamborghini Revuelto Deposit",
                subtitle = "Dealership RWA escrow allocation in Bellevue, WA",
                priceUsd = 5000.0,
                category = "RWA",
                seller = "Bellevue Exotic Motors Escrow",
                merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            ),
            postingStatus = "POSTED_LIVE",
            sourceMarketplace = "Bellevue RWA",
            postedAtUtc = "2026-12-01 11:00 UTC",
            hubCategory = "ONCHAIN_IP",
            tags = listOf("RWA", "Bellevue", "Revuelto"),
            isAnikaOfficial = false,
        ),
    )

    val items: List<CheckoutItem>
        get() = defaultPostedProducts().map { it.item }

    fun usdToEthWeiHex(totalUsd: Double, ethPriceUsd: Double): String {
        val safeEth = ethPriceUsd.takeIf { it > 10.0 } ?: 2500.0
        val ethAmount = BigDecimal.valueOf(totalUsd).divide(BigDecimal.valueOf(safeEth), 12, RoundingMode.HALF_UP)
        val wei = ethAmount.multiply(BigDecimal("1000000000000000000")).toBigInteger()
        return "0x" + wei.toString(16)
    }

    fun usdToEthFormatted(totalUsd: Double, ethPriceUsd: Double): Double {
        val safeEth = ethPriceUsd.takeIf { it > 10.0 } ?: 2500.0
        return totalUsd / safeEth
    }

    fun buildExternalRailUrl(method: String, totalUsd: Double, itemName: String): String {
        return when {
            method.contains("Google", ignoreCase = true) -> "https://pay.google.com"
            else -> "https://pay.coinbase.com/buy/select-asset?appId=anika-inc&presetFiatAmount=${totalUsd.toInt().coerceAtLeast(1)}&fiatCurrency=USD&memo=${android.net.Uri.encode(itemName)}"
        }
    }
}
