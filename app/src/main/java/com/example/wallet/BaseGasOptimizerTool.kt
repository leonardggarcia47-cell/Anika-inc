package com.example.wallet

import java.util.Locale

data class BaseGasEstimate(
    val currentBaseFeeGwei: Double,
    val blobGasPriceGwei: Double,
    val recommendedPriorityFeeGwei: Double,
    val estimatedL1DataFeeUsd: Double,
    val congestionLevel: String, // "OPTIMAL", "MODERATE", "CONGESTED"
    val autoTopupTriggered: Boolean,
    val treasuryEthBalance: Double,
    val timestampUtc: String,
)

object BaseGasOptimizerEngine {

    fun calculateEstimate(
        rawGasPriceWei: String?,
        treasuryEth: Double,
    ): BaseGasEstimate {
        val weiVal = parseHexBigInteger(rawGasPriceWei ?: "0x3b9aca00") // default 1 gwei
        val baseFeeGwei = weiVal.toDouble() / 1_000_000_000.0.coerceAtLeast(0.001)
        val blobFeeGwei = 0.0015 // Base L2 EIP-4844 blob gas is extremely low (~0.0015 gwei)
        val priorityFee = 0.01

        val congestion = when {
            baseFeeGwei > 0.1 -> "CONGESTED"
            baseFeeGwei > 0.03 -> "MODERATE"
            else -> "OPTIMAL"
        }

        val l1FeeUsd = baseFeeGwei * 21000 * 2500.0 / 1e9 * 0.15 // estimated batch submission fee
        val needsTopup = treasuryEth < 0.05

        return BaseGasEstimate(
            currentBaseFeeGwei = baseFeeGwei.coerceAtLeast(0.0001),
            blobGasPriceGwei = blobFeeGwei,
            recommendedPriorityFeeGwei = priorityFee,
            estimatedL1DataFeeUsd = l1FeeUsd.coerceAtLeast(0.001),
            congestionLevel = congestion,
            autoTopupTriggered = needsTopup,
            treasuryEthBalance = treasuryEth,
            timestampUtc = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(java.util.Date()),
        )
    }

    private fun parseHexBigInteger(hex: String): java.math.BigInteger {
        val clean = hex.trim().removePrefix("0x").ifEmpty { "0" }
        return runCatching { java.math.BigInteger(clean, 16) }.getOrDefault(java.math.BigInteger.valueOf(1000000000L))
    }
}
