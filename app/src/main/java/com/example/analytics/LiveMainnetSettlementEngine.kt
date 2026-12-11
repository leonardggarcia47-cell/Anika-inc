package com.example.analytics

import com.example.data.model.AnikaSeedData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class MainnetRailType(val label: String, val badgeColorName: String) {
    BASE_MAINNET("Base Mainnet (8453)", "CYAN"),
    ETHEREUM_L1("Ethereum L1 Mainnet", "VIOLET"),
    ARBITRUM_ONE("Arbitrum One", "BLUE"),
    COINBASE_PAY("Coinbase Pay Payout", "EMERALD"),
}

enum class SettlementStatus(val label: String) {
    SETTLED("SETTLED"),
    CONFIRMED("CONFIRMED"),
    VERIFIED_RECEIPT("VERIFIED_RECEIPT"),
    PENDING("PENDING"),
}

data class LiveMainnetSettlementRecord(
    val settlementId: String,
    val title: String,
    val counterpartyName: String,
    val rail: MainnetRailType,
    val amountUsd: Double,
    val amountToken: Double,
    val tokenSymbol: String,
    val transactionHash: String,
    val blockNumber: Long,
    val gasFeeGwei: Double,
    val gasFeeUsd: Double,
    val receiptHash: String,
    val status: SettlementStatus,
    val timestampUtc: String,
)

data class SettlementMetricsSummary(
    val totalVolumeUsd: Double,
    val totalGasFeesUsd: Double,
    val settledCount: Int,
    val verifiedReceiptCount: Int,
    val averageGasGwei: Double,
)

object LiveMainnetSettlementEngine {

    fun defaultSettlementRecords(): List<LiveMainnetSettlementRecord> {
        val now = currentUtcTimestamp()
        return listOf(
            LiveMainnetSettlementRecord(
                settlementId = "tx-settle-01",
                title = "IP License Royalty Payout — Anika Hub",
                counterpartyName = "leonardg.base.eth",
                rail = MainnetRailType.BASE_MAINNET,
                amountUsd = 14_500.0,
                amountToken = 4_239.76,
                tokenSymbol = "ANIKA",
                transactionHash = "0x8f9a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d7e8f9a0b1c2d3e4f5a6b7c8d9e0f1a",
                blockNumber = 24_891_402L,
                gasFeeGwei = 0.0042,
                gasFeeUsd = 0.18,
                receiptHash = "rcpt-base-8453-91042",
                status = SettlementStatus.VERIFIED_RECEIPT,
                timestampUtc = "2026-12-11T08:30:00Z",
            ),
            LiveMainnetSettlementRecord(
                settlementId = "tx-settle-02",
                title = "Promissory Note Settlement (UCC Article 3)",
                counterpartyName = "Federal Reserve / Treasury Node",
                rail = MainnetRailType.ETHEREUM_L1,
                amountUsd = 50_000.0,
                amountToken = 15.28,
                tokenSymbol = "ETH",
                transactionHash = "0x1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d7e8f9a0b1c2d3e4f5a6b7c8d9e0f1a2b",
                blockNumber = 21_490_120L,
                gasFeeGwei = 14.5,
                gasFeeUsd = 4.25,
                receiptHash = "rcpt-l1-eth-88102",
                status = SettlementStatus.SETTLED,
                timestampUtc = "2026-12-11T07:15:00Z",
            ),
            LiveMainnetSettlementRecord(
                settlementId = "tx-settle-03",
                title = "Suno & RouteNote Music Streaming Royalty",
                counterpartyName = "Garcia Sounds LLC",
                rail = MainnetRailType.COINBASE_PAY,
                amountUsd = 8_250.0,
                amountToken = 2_412.28,
                tokenSymbol = "ANIKA",
                transactionHash = "0x5c6d7e8f9a0b1c2d3e4f5a6b7c8d9e0f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d",
                blockNumber = 24_890_884L,
                gasFeeGwei = 0.0038,
                gasFeeUsd = 0.14,
                receiptHash = "rcpt-cbpay-44109",
                status = SettlementStatus.VERIFIED_RECEIPT,
                timestampUtc = "2026-12-11T05:45:00Z",
            ),
            LiveMainnetSettlementRecord(
                settlementId = "tx-settle-04",
                title = "Automotive RWA Title Escrow (Huracán EVO)",
                counterpartyName = "Lamborghini Seattle Vault",
                rail = MainnetRailType.BASE_MAINNET,
                amountUsd = 245_000.0,
                amountToken = 71_637.42,
                tokenSymbol = "ANIKA",
                transactionHash = "0x3e4f5a6b7c8d9e0f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d7e8f9a0b1c2d3e4f",
                blockNumber = 24_889_210L,
                gasFeeGwei = 0.0051,
                gasFeeUsd = 0.22,
                receiptHash = "rcpt-rwa-lambo-01928",
                status = SettlementStatus.VERIFIED_RECEIPT,
                timestampUtc = "2026-12-10T22:10:00Z",
            ),
            LiveMainnetSettlementRecord(
                settlementId = "tx-settle-05",
                title = "Cross-Border Arbitrum Bridge Settlement",
                counterpartyName = "Arbitrum Sequencer L2",
                rail = MainnetRailType.ARBITRUM_ONE,
                amountUsd = 22_400.0,
                amountToken = 6_549.70,
                tokenSymbol = "ANIKA",
                transactionHash = "0x9c0d1e2f3a4b5c6d7e8f9a0b1c2d3e4f5a6b7c8d9e0f1a2b3c4d5e6f7a8b9c0d",
                blockNumber = 289_410_552L,
                gasFeeGwei = 0.12,
                gasFeeUsd = 0.09,
                receiptHash = "rcpt-arb-one-99182",
                status = SettlementStatus.CONFIRMED,
                timestampUtc = "2026-12-10T18:20:00Z",
            ),
        )
    }

    fun computeMetrics(records: List<LiveMainnetSettlementRecord>): SettlementMetricsSummary {
        val totalVol = records.sumOf { it.amountUsd }
        val totalGas = records.sumOf { it.gasFeeUsd }
        val settled = records.count { it.status == SettlementStatus.SETTLED }
        val verified = records.count { it.status == SettlementStatus.VERIFIED_RECEIPT }
        val avgGas = if (records.isEmpty()) 0.0 else records.sumOf { it.gasFeeGwei } / records.size

        return SettlementMetricsSummary(
            totalVolumeUsd = totalVol,
            totalGasFeesUsd = totalGas,
            settledCount = settled,
            verifiedReceiptCount = verified,
            averageGasGwei = avgGas,
        )
    }

    private fun currentUtcTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
