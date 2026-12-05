package com.example.wallet

import com.example.data.model.AnikaPartnershipTemplates
import com.example.data.model.AnikaSeedData
import com.example.data.model.PartnershipAgreement
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Locale

enum class PayRailMode(val label: String) {
    LAN_WIFI("LAN Wi-Fi"),
    BASE_PAY("Base L2 (EIP-681)"),
    CASH_APP("Cash App"),
}

data class SwapEstimateResult(
    val inputUsd: Double,
    val ethEquivalent: Double,
    val cbEthEquivalent: Double,
    val anikaEquivalent: Double,
    val estimatedSwapGasUnits: Long,
    val gasGwei: Double,
    val estimatedGasEth: Double,
    val estimatedGasUsd: Double,
)

data class RoyaltyAllocation(
    val partnerKey: String,
    val partnerName: String,
    val royaltyPercent: Double,
    val allocationUsd: Double,
    val settlementRail: String,
)

object AnikaOperatorTools {
    const val DEFAULT_PROTOCOL_TX_HASH =
        "0xffd6b5834e4a850f3496bdebf64e99634d437027ea645a5b8975addce5a48896"
    const val PROTOCOL_CONTRACT_ADDRESS = "0x94f1A95D6F2C29a4A1Ac98e5Fe25fFd70e8A64bF"
    const val BASE_SWAP_GAS_UNITS = 145_000L
    const val DEFAULT_ANIKA_PER_USD = 42.0

    fun detectLocalWifiIpv4(): String {
        return runCatching {
            val candidates = mutableListOf<Inet4Address>()
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching "127.0.0.1"
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val name = iface.name.lowercase(Locale.US)
                if (name.startsWith("tun") || name.startsWith("tap") || name.startsWith("dummy")) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        candidates += addr
                    }
                }
            }
            val siteLocal = candidates.firstOrNull { it.isSiteLocalAddress }
            (siteLocal ?: candidates.firstOrNull())?.hostAddress ?: "127.0.0.1"
        }.getOrDefault("127.0.0.1")
    }

    fun buildSameWifiPayUri(
        hostIp: String,
        recipientTag: String,
        amountUsd: Double,
        mode: PayRailMode,
        ethPriceUsd: Double = 2500.0,
    ): String {
        val cleanIp = hostIp.trim().ifBlank { "127.0.0.1" }
        val rawTag = recipientTag.trim().ifBlank { "\$leonardgg100" }
        val normalizedTag = if (rawTag.startsWith("$") || rawTag.contains(".")) rawTag else "$$rawTag"
        val cashHandle = normalizedTag.removePrefix("$")
        val safeAmount = amountUsd.coerceAtLeast(0.0)
        val amountStr = if (safeAmount % 1.0 == 0.0) {
            String.format(Locale.US, "%.0f", safeAmount)
        } else {
            String.format(Locale.US, "%.2f", safeAmount)
        }

        return when (mode) {
            PayRailMode.LAN_WIFI ->
                "http://$cleanIp:8080/pay?to=$normalizedTag&amount=$amountStr&ens=${AnikaSeedData.profile.ensName}"

            PayRailMode.BASE_PAY -> {
                val safeEthUsd = if (ethPriceUsd > 0.0) ethPriceUsd else 2500.0
                val weiValue = BigDecimal(safeAmount)
                    .divide(BigDecimal(safeEthUsd), 18, RoundingMode.HALF_UP)
                    .multiply(BigDecimal("1000000000000000000"))
                    .toBigInteger()
                "ethereum:${AnikaSeedData.VALIDATOR_TREASURY_ADDRESS}@8453?value=$weiValue"
            }

            PayRailMode.CASH_APP ->
                "https://cash.app/$$cashHandle/$amountStr"
        }
    }

    fun estimateSwapConversionAndGas(
        usdAmount: Double,
        ethPriceUsd: Double,
        gasGwei: Double,
        anikaPerUsd: Double = DEFAULT_ANIKA_PER_USD,
    ): SwapEstimateResult {
        val safeUsd = usdAmount.coerceAtLeast(0.0)
        val safeEthPrice = if (ethPriceUsd > 0.0) ethPriceUsd else 2500.0
        val safeGasGwei = gasGwei.coerceAtLeast(0.001)
        val ethEq = safeUsd / safeEthPrice
        val cbEthEq = ethEq * 0.928 // Standard cbETH staking ratio approximation
        val anikaEq = safeUsd * anikaPerUsd

        val gasEth = (BASE_SWAP_GAS_UNITS.toDouble() * safeGasGwei) / 1_000_000_000.0
        val gasUsd = gasEth * safeEthPrice

        return SwapEstimateResult(
            inputUsd = safeUsd,
            ethEquivalent = ethEq,
            cbEthEquivalent = cbEthEq,
            anikaEquivalent = anikaEq,
            estimatedSwapGasUnits = BASE_SWAP_GAS_UNITS,
            gasGwei = safeGasGwei,
            estimatedGasEth = gasEth,
            estimatedGasUsd = gasUsd,
        )
    }

    fun computeRoyaltyBreakdown(
        grossRevenueUsd: Double,
        agreements: List<PartnershipAgreement>,
    ): List<RoyaltyAllocation> {
        val safeRevenue = grossRevenueUsd.coerceAtLeast(0.0)
        val activeAgreements = agreements
            .filter { it.status != "ARCHIVED" }
            .ifEmpty { AnikaPartnershipTemplates.defaultDrafts("operator") }

        return activeAgreements.map { agreement ->
            val pct = agreement.royaltyPercent.coerceIn(0.0, 100.0)
            RoyaltyAllocation(
                partnerKey = agreement.partnerKey,
                partnerName = agreement.partnerName.ifBlank { agreement.partnerKey },
                royaltyPercent = pct,
                allocationUsd = safeRevenue * (pct / 100.0),
                settlementRail = agreement.settlementRail.ifBlank { "Base L2 (8453) • leonardg.base.eth" },
            )
        }
    }

    fun estimateWavMasterOutputSizeBytes(
        durationMs: Long,
        sampleRateHz: Int,
        bitDepth: Int,
        channels: Int,
    ): Long {
        val safeSec = (durationMs.coerceAtLeast(0L) / 1000.0)
        val bytesPerSec = sampleRateHz.toDouble() * channels.toDouble() * (bitDepth / 8.0)
        return 44L + (safeSec * bytesPerSec).toLong()
    }

    fun buildAudioMasterManifestSummary(
        sourceName: String,
        sampleRateHz: Int,
        bitDepth: Int,
        channels: Int,
        durationMs: Long,
        outputPath: String,
    ): String {
        val chLabel = if (channels == 1) "Mono" else "Stereo"
        return String.format(
            Locale.US,
            "Anika Master WAV • Source=%s | PCM %d-bit %d Hz %s | %.2fs | Path=%s",
            sourceName,
            bitDepth,
            sampleRateHz,
            chLabel,
            durationMs / 1000.0,
            outputPath,
        )
    }
}
