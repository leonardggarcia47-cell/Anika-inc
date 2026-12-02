package com.example.wallet

import com.example.data.model.AnikaSeedData
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class GooglePartnershipConfig(
    val partnerName: String = "Google LLC (Platform Integration & App Building)",
    val googleTreasuryAddress: String = "0x8f73106E70B556bc88dd36131A2650b1bd81dF28", // Designated Google Developer Base Treasury
    val sharePercent: Double = 18.5,
    val cadenceDays: Int = 7, // Weekly payout cycle
    val accumulatedGrossUsd: Double = 12450.0,
    val netShareUsd: Double = 2303.25,
    val lastPayoutUtc: String = "2026-11-25T00:00:00.000Z",
    val nextScheduledPayoutUtc: String = "2026-12-02T00:00:00.000Z",
    val settlementRail: String = "Base L2 (8453) • USDC • leonardg.base.eth",
)

data class GoogleWeeklySettlementRecord(
    val id: String,
    val recipientAddress: String,
    val amountEth: String,
    val amountUsd: Double,
    val sharePercent: Double,
    val txHashOrSignature: String,
    val cadenceLabel: String,
    val status: String, // "DISPATCHED_TO_BASE", "STAGED_IN_ROOM_VAULT", "SETTLED"
    val timestampUtc: String,
)

object GoogleWeeklySettlementEngine {

    const val GOOGLE_DEFAULT_TREASURY = "0x8f73106E70B556bc88dd36131A2650b1bd81dF28"

    fun calculateWeeklyShare(grossRevenueUsd: Double, sharePercent: Double): Double {
        val gross = grossRevenueUsd.coerceAtLeast(0.0)
        val pct = sharePercent.coerceIn(0.0, 100.0)
        return BigDecimal(gross)
            .multiply(BigDecimal(pct))
            .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
            .toDouble()
    }

    fun ethEquivalentFromUsd(usdAmount: Double, ethSpotUsd: Double?): BigDecimal {
        val rate = if (ethSpotUsd != null && ethSpotUsd > 100.0) ethSpotUsd else 2650.0
        return BigDecimal(usdAmount.coerceAtLeast(0.0))
            .divide(BigDecimal(rate), 6, RoundingMode.HALF_UP)
    }

    fun buildSettlementPayloadJson(
        config: GooglePartnershipConfig,
        payoutUsd: Double,
        payoutEth: BigDecimal,
        timestampUtc: String = currentUtcTimestampIso(),
    ): String {
        return JSONObject().apply {
            put("schema", "anika.google.weekly.settlement.v1")
            put("partner", config.partnerName)
            put("destinationTreasury", config.googleTreasuryAddress)
            put("settlementRail", config.settlementRail)
            put("sharePercent", config.sharePercent)
            put("grossRevenueUsd", config.accumulatedGrossUsd)
            put("netPayoutUsd", payoutUsd)
            put("payoutEth", payoutEth.toPlainString())
            put("cadence", "Weekly (${config.cadenceDays} Days)")
            put("timestampUtc", timestampUtc)
        }.toString(2)
    }

    fun currentUtcTimestampIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
