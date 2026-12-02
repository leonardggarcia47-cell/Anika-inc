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

object AnikaOnlineCatalog {
    val categories = listOf("ALL", "RWA", "TOKEN", "HARDWARE", "DIGITAL_GOOD")

    val items = listOf(
        CheckoutItem(
            id = "item-anika-token",
            title = "10,000 \$ANIKA Utility Tokens",
            subtitle = "Base Mainnet ERC-20 instant treasury settlement",
            priceUsd = 250.0,
            category = "TOKEN",
            seller = "Anika Base Protocol",
            merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        ),
        CheckoutItem(
            id = "item-studio-monitor",
            title = "Anika 432 Hz Studio Reference DAC",
            subtitle = "Lossless portable DAC tuned for Android & spatial audio",
            priceUsd = 189.0,
            category = "HARDWARE",
            seller = "Garcia Acoustics • Seattle WA",
            merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        ),
        CheckoutItem(
            id = "item-vinyl",
            title = "Leonard Garcia '432 Hz Sonic Citadel' Vinyl",
            subtitle = "Limited edition 180g LP + Base Mainnet ownership deed",
            priceUsd = 75.0,
            category = "DIGITAL_GOOD",
            seller = "Anika Music Merch",
            merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        ),
        CheckoutItem(
            id = "item-ip-license",
            title = "Base IP Architecture Commercial License",
            subtitle = "Multi-tier streaming synchronization & stem rights",
            priceUsd = 499.0,
            category = "DIGITAL_GOOD",
            seller = "Anika IP Vault",
            merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        ),
        CheckoutItem(
            id = "item-lambo",
            title = "Bellevue Lamborghini Revuelto Deposit",
            subtitle = "Dealership RWA escrow allocation in Bellevue, WA",
            priceUsd = 5000.0,
            category = "RWA",
            seller = "Bellevue Exotic Motors Escrow",
            merchantAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        ),
    )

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
