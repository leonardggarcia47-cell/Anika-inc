package com.example.ledger

enum class IpAssetOrigin(val label: String) {
    AI_STUDIO_APP("AI Studio App"),
    TOKENIZATION_STUDIO("Tokenization Studio"),
    COLLATERAL_WALLET("Collateral Wallet"),
    SMART_CONTRACT("Smart Contract"),
    SOFTWARE_TOOL("Software Tool"),
    AUDIO_MASTER("Audio Master"),
    VISUAL_WORLD("Visual World"),
    PATENT_DOCKET("Patent Docket"),
    WRITTEN_SPEC("Written IP / Spec"),
}

enum class IpValuationMethod(val label: String, val note: String) {
    OWNER_DECLARED(
        label = "Owner-Declared",
        note = "Set by Leonard Garcia / Anika Inc (unappraised until certified).",
    ),
    RELIEF_FROM_ROYALTY(
        label = "Relief-from-Royalty",
        note = "PV of avoided licensing fees (income approach, advisory estimate).",
    ),
    COST_APPROACH(
        label = "Cost Approach (ASC 350-40)",
        note = "Historical rebuild/development cost basis.",
    ),
    MARKET_COMP(
        label = "Market Comparables",
        note = "Arm's-length market transaction reference.",
    ),
}

enum class IpLedgerEventType(val label: String) {
    ROYALTY_ACCRUED("Royalty Accrued"),
    PARTNER_PAYOUT_RECEIVED("Partner Payout Received"),
    CREATOR_PAYOUT_RECORDED("Creator Payout (Expense)"),
    VALUATION_ADJUSTMENT("Valuation Update"),
}

enum class IpPayoutStatus(val label: String) {
    ACCRUED("ACCRUED"),
    PENDING_PARTNER("PENDING PAYOUT"),
    RECEIVED_OFFCHAIN("RECEIVED (OFF-CHAIN)"),
    RECEIVED_ONCHAIN("RECEIVED (ON-CHAIN)"),
    WAIVED_0_PERCENT("0% CREATOR PAYOUT"),
}

enum class IpLedgerTab(val label: String) {
    REGISTER("Register"),
    VALUATIONS("Valuations"),
    PAYOUTS("Royalties"),
    EXPORT("Export"),
}

data class AiStudioIpLedgerEntry(
    val id: String,
    val title: String,
    val description: String,
    val origin: IpAssetOrigin,
    val sourceModule: String,
    val createdOnAiStudioUtc: String,
    val updatedAtUtc: String,
    val creatorAttribution: String = "Leonard Garcia / Anika Incorporated",
    val contractOrRef: String = "",
    val tokenStandard: String = "OFF-CHAIN DEED",
    val valuationMethod: IpValuationMethod = IpValuationMethod.OWNER_DECLARED,
    val estimatedValueUsd: Double = 0.0,
    val aiAdvisoryValueUsd: Double? = null,
    val incomingRoyaltyRatePercent: Double = 10.0,
    val creatorPayoutPercent: Double = 100.0,
    val copyrightStatus: String = "Human-Authored / Trade Secret",
    val linkedSourceId: String? = null,
    val provenanceSha256: String = "",
) {
    val borrowingBaseUsd: Double get() = estimatedValueUsd * 0.50
    val isValued: Boolean get() = estimatedValueUsd > 0.0
}

data class IpRoyaltyPayoutEvent(
    val id: String,
    val ipEntryId: String,
    val ipTitle: String,
    val timestampUtc: String,
    val counterparty: String,
    val eventType: IpLedgerEventType,
    val grossBaseUsd: Double,
    val royaltyRatePercent: Double,
    val incomingRoyaltyUsd: Double,
    val creatorPaidOutUsd: Double = 0.0,
    val settlementRail: String = "Local Accounting Entry",
    val txOrInvoiceRef: String = "",
    val status: IpPayoutStatus,
    val notes: String = "",
    val previousEventHash: String,
    val entryHashSha256: String,
) {
    val netToCreatorUsd: Double get() = incomingRoyaltyUsd - creatorPaidOutUsd
}

data class ReliefFromRoyaltyResult(
    val annualProjectedRevenueUsd: Double,
    val royaltyRatePercent: Double,
    val discountRatePercent: Double,
    val usefulLifeYears: Int,
    val annualRoyaltySavingsUsd: Double,
    val annuityFactor: Double,
    val presentValueUsd: Double,
    val borrowingBaseUsd: Double,
)

data class AiStudioIpLedgerSnapshot(
    val entries: List<AiStudioIpLedgerEntry> = emptyList(),
    val events: List<IpRoyaltyPayoutEvent> = emptyList(),
) {
    val totalValuationUsd: Double get() = entries.sumOf { it.estimatedValueUsd }
    val totalBorrowingBaseUsd: Double get() = totalValuationUsd * 0.50
    val valuedAssetsCount: Int get() = entries.count { it.isValued }

    val totalIncomingRoyaltiesAccruedUsd: Double
        get() = events
            .filter {
                it.eventType == IpLedgerEventType.ROYALTY_ACCRUED ||
                    it.eventType == IpLedgerEventType.PARTNER_PAYOUT_RECEIVED
            }
            .sumOf { it.incomingRoyaltyUsd }

    val totalIncomingRoyaltiesReceivedUsd: Double
        get() = events
            .filter {
                it.status == IpPayoutStatus.RECEIVED_OFFCHAIN ||
                    it.status == IpPayoutStatus.RECEIVED_ONCHAIN
            }
            .sumOf { it.incomingRoyaltyUsd }

    val totalPendingPartnerPayoutsUsd: Double
        get() = events
            .filter {
                it.status == IpPayoutStatus.ACCRUED ||
                    it.status == IpPayoutStatus.PENDING_PARTNER
            }
            .sumOf { it.incomingRoyaltyUsd }

    val totalCreatorPaidOutUsd: Double
        get() = events.sumOf { it.creatorPaidOutUsd }

    val netCreatorRoyaltyPositionUsd: Double
        get() = (totalIncomingRoyaltiesReceivedUsd + totalPendingPartnerPayoutsUsd) - totalCreatorPaidOutUsd

    fun incomingAccruedFor(entryId: String): Double =
        events.filter {
            it.ipEntryId == entryId &&
                (it.status == IpPayoutStatus.ACCRUED || it.status == IpPayoutStatus.PENDING_PARTNER)
        }.sumOf { it.incomingRoyaltyUsd }

    fun incomingReceivedFor(entryId: String): Double =
        events.filter {
            it.ipEntryId == entryId &&
                (it.status == IpPayoutStatus.RECEIVED_OFFCHAIN || it.status == IpPayoutStatus.RECEIVED_ONCHAIN)
        }.sumOf { it.incomingRoyaltyUsd }

    fun creatorPaidOutFor(entryId: String): Double =
        events.filter { it.ipEntryId == entryId }.sumOf { it.creatorPaidOutUsd }
}

data class AiStudioIpLedgerUiState(
    val activeTab: IpLedgerTab = IpLedgerTab.REGISTER,
    val snapshot: AiStudioIpLedgerSnapshot = AiStudioIpLedgerSnapshot(),
    val chainIntegrityValid: Boolean = true,
    val brokenChainEventId: String? = null,
    val statusMessage: String = "AI Studio IP Ledger ready. All creator payouts default to 0.0% ($0.00).",
    val errorMessage: String? = null,
)
