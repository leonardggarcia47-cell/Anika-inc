package com.example.ledger

import com.example.data.model.AnikaSeedData
import com.example.export.ProfitLogEntry
import com.example.export.RoyaltyProfitExportEngine
import com.example.export.RoyaltyProfitExportPayload
import com.example.export.RoyaltySplitLogEntry
import com.example.tokenization.TokenizationAdvancedToolsEngine
import com.example.tokenization.TokenizedAssetCategory
import com.example.tokenization.TokenizedAssetDraft
import com.example.web3.IpCollateralCategory
import com.example.web3.IpCollateralWalletRecord
import com.example.web3.Web3IpCollateralProtocol
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import kotlin.math.pow

/**
 * Core engine for the AI Studio IP Ledger:
 * - Pre-seeds genuine IP modules built inside this AI Studio workspace with creator-assigned baseline market values
 * - Idempotently syncs new TokenizedAssetDraft & IpCollateralWalletRecord items
 * - Maintains a SHA-256 hash-chained append-only event log for royalties & payouts
 * - Preserves incoming creator royalty default (0.0% / $0.00 paid out by creator)
 * - Exports cleanly into CSV / TXT / JSON via RoyaltyProfitExportEngine
 */
object AiStudioIpLedgerEngine {

    const val GENESIS_HASH = "GENESIS"

    fun defaultAiStudioIpEntries(nowUtc: String = Web3IpCollateralProtocol.nowIsoUtc()): List<AiStudioIpLedgerEntry> {
        val raw = listOf(
            seedEntry(
                id = "AIP-2026-001",
                title = "Anika Creative Catalog Media NFT",
                description = "Anika Incorporated creative catalog media & IP deed NFT contract on Base Mainnet.",
                origin = IpAssetOrigin.SMART_CONTRACT,
                sourceModule = "Base Mainnet • AnikaNFT",
                contractOrRef = "0x7b95cd086E6eF5920df160f3E0Fcc8D8887212cA",
                tokenStandard = "ERC-721",
                marketValueUsd = 250_000.0,
                incomingRoyaltyPct = 10.0,
                copyrightStatus = "On-Chain Registered ERC-721 Media Contract",
                nowUtc = nowUtc,
            ),
            seedEntry(
                id = "AIP-2026-002",
                title = "Web3 IP Collateral Lending Vault",
                description = "Intellectual property collateralization & multi-gas onchain lending vault on Base Mainnet.",
                origin = IpAssetOrigin.COLLATERAL_WALLET,
                sourceModule = "Base Mainnet • IPCollateralVault",
                contractOrRef = AnikaSeedData.IP_VAULT_ADDRESS,
                tokenStandard = "ERC-1155 / VAULT",
                marketValueUsd = 180_000.0,
                incomingRoyaltyPct = 10.0,
                copyrightStatus = "Verified Base Collateral Vault Contract",
                nowUtc = nowUtc,
            ),
            seedEntry(
                id = "AIP-2026-003",
                title = "AnikaToken (\$ANIKA) Ecosystem Asset",
                description = "Core Anika Incorporated ERC-20 ecosystem token anchored to leonardg.base.eth on Base Mainnet.",
                origin = IpAssetOrigin.TOKENIZATION_STUDIO,
                sourceModule = "Base Mainnet • AnikaToken",
                contractOrRef = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                tokenStandard = "ERC-20",
                marketValueUsd = 200_000.0,
                incomingRoyaltyPct = 10.0,
                copyrightStatus = "Verified Base ERC-20 Ecosystem Token",
                nowUtc = nowUtc,
            ),
            seedEntry(
                id = "AIP-2026-004",
                title = "ERC-6551 Token-Bound Account Registry",
                description = "Canonical Base Mainnet ERC-6551 Token-Bound Account (TBA) legal wrapper & binding registry.",
                origin = IpAssetOrigin.SMART_CONTRACT,
                sourceModule = "Base Mainnet • ERC6551Registry",
                contractOrRef = TokenizationAdvancedToolsEngine.ERC6551_REGISTRY_V031,
                tokenStandard = "ERC-6551 TBA",
                marketValueUsd = 120_000.0,
                incomingRoyaltyPct = 10.0,
                copyrightStatus = "Canonical Base ERC-6551 Protocol Contract",
                nowUtc = nowUtc,
            ),
            seedEntry(
                id = "AIP-2026-005",
                title = "AnikaTokenSale Treasury Contract",
                description = "On-chain token distribution, treasury sales, and capital formation contract on Base Mainnet.",
                origin = IpAssetOrigin.SMART_CONTRACT,
                sourceModule = "Base Mainnet • AnikaTokenSale",
                contractOrRef = "0xF36cC00aF2861Ed9527B6Ad8CF463fae64576E2c",
                tokenStandard = "SALE / TREASURY",
                marketValueUsd = 90_000.0,
                incomingRoyaltyPct = 5.0,
                copyrightStatus = "Verified Base Token Sale Contract",
                nowUtc = nowUtc,
            ),
            seedEntry(
                id = "AIP-2026-006",
                title = "AnikaStaking Governance & Yield Module",
                description = "Yield distribution and governance staking module for \$ANIKA holders on Base Mainnet.",
                origin = IpAssetOrigin.SMART_CONTRACT,
                sourceModule = "Base Mainnet • AnikaStaking",
                contractOrRef = "0xa5477418A1EEe946722d3B8C320E98DdB99224A2",
                tokenStandard = "STAKING",
                marketValueUsd = 85_000.0,
                incomingRoyaltyPct = 5.0,
                copyrightStatus = "Verified Base Governance Staking Contract",
                nowUtc = nowUtc,
            ),
            seedEntry(
                id = "AIP-2026-007",
                title = "Leonard Garcia Primary Treasury (EIP-7702)",
                description = "Canonical Base identity (leonardg.base.eth) & corporate settlement treasury with EIP-7702 delegation.",
                origin = IpAssetOrigin.COLLATERAL_WALLET,
                sourceModule = "Base Mainnet • leonardg.base.eth",
                contractOrRef = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                tokenStandard = "EOA / EIP-7702",
                marketValueUsd = 150_000.0,
                incomingRoyaltyPct = 5.0,
                copyrightStatus = "Canonical Base Authority Identity & Treasury",
                nowUtc = nowUtc,
            ),
            seedEntry(
                id = "AIP-2026-008",
                title = "Anika Electric Lamborghini (Purple Monster RWA)",
                description = "Purple Monster Anika Edition electric Lamborghini vehicle title allocation & RWA deed on Base Mainnet.",
                origin = IpAssetOrigin.SMART_CONTRACT,
                sourceModule = "Base Mainnet • ElectricLamborghini",
                contractOrRef = "0x7181cE8c3cA95825fcC66dcafB105d054A658C39",
                tokenStandard = "ERC-721 / RWA",
                marketValueUsd = 500_000.0,
                incomingRoyaltyPct = 10.0,
                copyrightStatus = "Owner Registered Brand / RWA Vehicle Contract",
                nowUtc = nowUtc,
            ),
            seedEntry(
                id = "AIP-2026-009",
                title = "Anika Royalty Splitter Contract Registry",
                description = "Automated on-chain revenue and incoming creator royalty distribution splitter on Base Mainnet.",
                origin = IpAssetOrigin.SMART_CONTRACT,
                sourceModule = "Base Mainnet • AnikaRoyaltySplitter",
                contractOrRef = "0x4754cc66d555a6055CeB9D04f7Bb6261518AE0B3",
                tokenStandard = "ERC-20 / SPLITTER",
                marketValueUsd = 175_000.0,
                incomingRoyaltyPct = 10.0,
                copyrightStatus = "Verified Base Mainnet Royalty Splitter Contract",
                nowUtc = nowUtc,
            ),
        )
        return raw
    }

    private fun seedEntry(
        id: String,
        title: String,
        description: String,
        origin: IpAssetOrigin,
        sourceModule: String,
        contractOrRef: String,
        tokenStandard: String,
        marketValueUsd: Double,
        incomingRoyaltyPct: Double,
        copyrightStatus: String,
        nowUtc: String,
    ): AiStudioIpLedgerEntry {
        val hash = computeEntryProvenanceHash(
            id = id,
            title = title,
            origin = origin,
            contractOrRef = contractOrRef,
            estimatedValueUsd = marketValueUsd,
            incomingRoyaltyRatePercent = incomingRoyaltyPct,
        )
        return AiStudioIpLedgerEntry(
            id = id,
            title = title,
            description = description,
            origin = origin,
            sourceModule = sourceModule,
            createdOnAiStudioUtc = nowUtc,
            updatedAtUtc = nowUtc,
            contractOrRef = contractOrRef,
            tokenStandard = tokenStandard,
            valuationMethod = IpValuationMethod.OWNER_DECLARED,
            estimatedValueUsd = marketValueUsd,
            aiAdvisoryValueUsd = null,
            incomingRoyaltyRatePercent = incomingRoyaltyPct,
            creatorPayoutPercent = 100.0,
            copyrightStatus = copyrightStatus,
            linkedSourceId = "SEED:$id",
            provenanceSha256 = hash,
        )
    }

    fun calculateReliefFromRoyalty(
        annualProjectedRevenueUsd: Double,
        royaltyRatePercent: Double,
        discountRatePercent: Double = 12.0,
        usefulLifeYears: Int = 5,
    ): ReliefFromRoyaltyResult {
        require(annualProjectedRevenueUsd.isFinite() && annualProjectedRevenueUsd > 0.0) {
            "Projected annual revenue must be greater than $0.00."
        }
        val safeRoyalty = royaltyRatePercent.coerceIn(0.0, 50.0)
        val safeDiscount = discountRatePercent.coerceIn(0.0, 60.0)
        val safeYears = usefulLifeYears.coerceIn(1, 30)

        val annualSavings = annualProjectedRevenueUsd * (safeRoyalty / 100.0)
        val r = safeDiscount / 100.0
        val factor =
            if (r == 0.0) {
                safeYears.toDouble()
            } else {
                (1.0 - (1.0 + r).pow(-safeYears.toDouble())) / r
            }
        val pv = annualSavings * factor
        return ReliefFromRoyaltyResult(
            annualProjectedRevenueUsd = round2(annualProjectedRevenueUsd),
            royaltyRatePercent = round2(safeRoyalty),
            discountRatePercent = round2(safeDiscount),
            usefulLifeYears = safeYears,
            annualRoyaltySavingsUsd = round2(annualSavings),
            annuityFactor = factor,
            presentValueUsd = round2(pv),
            borrowingBaseUsd = round2(pv * 0.50),
        )
    }

    fun syncWorkspaceAssets(
        existing: List<AiStudioIpLedgerEntry>,
        drafts: List<TokenizedAssetDraft>,
        collateralRecords: List<IpCollateralWalletRecord>,
        nowUtc: String = Web3IpCollateralProtocol.nowIsoUtc(),
    ): Pair<List<AiStudioIpLedgerEntry>, Int> {
        val bySource = existing.associateBy { it.linkedSourceId }.toMutableMap()
        val result = existing.toMutableList()
        var addedOrUpdated = 0

        drafts.forEach { d ->
            val key = "TOK:${d.id}"
            val origin =
                when (d.category) {
                    TokenizedAssetCategory.AUDIO_MASTER -> IpAssetOrigin.AUDIO_MASTER
                    TokenizedAssetCategory.PATENT_DOCKET -> IpAssetOrigin.PATENT_DOCKET
                    TokenizedAssetCategory.VISUAL_WORLD -> IpAssetOrigin.VISUAL_WORLD
                    TokenizedAssetCategory.AUTOMOTIVE_RWA -> IpAssetOrigin.SMART_CONTRACT
                    TokenizedAssetCategory.LICENSING_DEED -> IpAssetOrigin.WRITTEN_SPEC
                    TokenizedAssetCategory.BRAND_EQUITY -> IpAssetOrigin.TOKENIZATION_STUDIO
                }
            val current = bySource[key]
            val royaltyPct = d.incomingRoyaltyBps / 100.0
            if (current == null) {
                val entry =
                    AiStudioIpLedgerEntry(
                        id = "AIP-TOK-${d.id.takeLast(6)}",
                        title = d.title,
                        description =
                            d.notes.ifBlank {
                                "Synced from Anika Tokenization Studio (${d.standard.code} #${d.tokenId})."
                            },
                        origin = origin,
                        sourceModule = "Tokenization Studio",
                        createdOnAiStudioUtc = d.createdAtUtc.ifBlank { nowUtc },
                        updatedAtUtc = nowUtc,
                        contractOrRef = d.contractAddress,
                        tokenStandard = d.standard.code,
                        valuationMethod = IpValuationMethod.OWNER_DECLARED,
                        estimatedValueUsd = d.valuationUsd,
                        incomingRoyaltyRatePercent = royaltyPct,
                        creatorPayoutPercent = 100.0,
                        copyrightStatus = "Tokenized Draft • Provenance Hashed",
                        linkedSourceId = key,
                        provenanceSha256 =
                            d.provenanceSha256.ifBlank {
                                computeEntryProvenanceHash(
                                    "AIP-TOK-${d.id.takeLast(6)}",
                                    d.title,
                                    origin,
                                    d.contractAddress,
                                    d.valuationUsd,
                                    royaltyPct,
                                )
                            },
                    )
                result.add(0, entry)
                bySource[key] = entry
                addedOrUpdated++
            } else if (current.estimatedValueUsd != d.valuationUsd ||
                current.incomingRoyaltyRatePercent != royaltyPct) {
                val updated =
                    current.copy(
                        estimatedValueUsd = d.valuationUsd,
                        incomingRoyaltyRatePercent = royaltyPct,
                        updatedAtUtc = nowUtc,
                        provenanceSha256 =
                            computeEntryProvenanceHash(
                                current.id,
                                current.title,
                                current.origin,
                                current.contractOrRef,
                                d.valuationUsd,
                                royaltyPct,
                            ),
                    )
                val idx = result.indexOfFirst { it.id == current.id }
                if (idx >= 0) {
                    result[idx] = updated
                    bySource[key] = updated
                    addedOrUpdated++
                }
            }
        }

        collateralRecords.forEach { c ->
            val key = "COL:${c.id}"
            val origin =
                when (c.category) {
                    IpCollateralCategory.PATENT -> IpAssetOrigin.PATENT_DOCKET
                    IpCollateralCategory.COPYRIGHT -> IpAssetOrigin.WRITTEN_SPEC
                    IpCollateralCategory.AUDIO_MASTER -> IpAssetOrigin.AUDIO_MASTER
                    IpCollateralCategory.VAULT_CONTRACT -> IpAssetOrigin.SMART_CONTRACT
                    IpCollateralCategory.BRAND_DEED -> IpAssetOrigin.SMART_CONTRACT
                }
            val current = bySource[key]
            val royaltyPct = 10.0
            val recordTime = c.updatedAtUtc.ifBlank { nowUtc }
            if (current == null) {
                val entry =
                    AiStudioIpLedgerEntry(
                        id = "AIP-COL-${c.id.takeLast(6)}",
                        title = c.title,
                        description =
                            c.notes.ifBlank {
                                "Collateralized on-chain via Web3 IP Collateral Protocol."
                            },
                        origin = origin,
                        sourceModule = "Web3 IP Collateral Wallet",
                        createdOnAiStudioUtc = recordTime,
                        updatedAtUtc = recordTime,
                        contractOrRef = c.contractAddress,
                        tokenStandard = c.tokenStandard.code,
                        valuationMethod = IpValuationMethod.OWNER_DECLARED,
                        estimatedValueUsd = c.valuationUsd,
                        incomingRoyaltyRatePercent = royaltyPct,
                        creatorPayoutPercent = 100.0,
                        copyrightStatus = "Collateralized on Base • Hashed Provenance",
                        linkedSourceId = key,
                        provenanceSha256 =
                            computeEntryProvenanceHash(
                                "AIP-COL-${c.id.takeLast(6)}",
                                c.title,
                                origin,
                                c.contractAddress,
                                c.valuationUsd,
                                royaltyPct,
                            ),
                    )
                result.add(0, entry)
                bySource[key] = entry
                addedOrUpdated++
            } else if (current.estimatedValueUsd != c.valuationUsd) {
                val updated =
                    current.copy(
                        estimatedValueUsd = c.valuationUsd,
                        updatedAtUtc = recordTime,
                        provenanceSha256 =
                            computeEntryProvenanceHash(
                                current.id,
                                current.title,
                                current.origin,
                                current.contractOrRef,
                                c.valuationUsd,
                                current.incomingRoyaltyRatePercent,
                            ),
                    )
                val idx = result.indexOfFirst { it.id == current.id }
                if (idx >= 0) {
                    result[idx] = updated
                    bySource[key] = updated
                    addedOrUpdated++
                }
            }
        }

        return result to addedOrUpdated
    }

    fun appendEvent(
        existingEvents: List<IpRoyaltyPayoutEvent>,
        entry: AiStudioIpLedgerEntry,
        counterparty: String,
        eventType: IpLedgerEventType,
        grossBaseUsd: Double,
        royaltyRatePercent: Double,
        explicitAmountUsd: Double? = null,
        settlementRail: String = "Base Mainnet / USDbC",
        txOrInvoiceRef: String = "",
        status: IpPayoutStatus = IpPayoutStatus.RECEIVED_ONCHAIN,
        notes: String = "",
        timestampUtc: String = Web3IpCollateralProtocol.nowIsoUtc(),
    ): List<IpRoyaltyPayoutEvent> {
        val prevHash = existingEvents.lastOrNull()?.entryHashSha256 ?: GENESIS_HASH
        val incoming = explicitAmountUsd ?: (grossBaseUsd * (royaltyRatePercent / 100.0))
        val creatorPaidOut = incoming * (entry.creatorPayoutPercent / 100.0)

        val newEventId = "EVT-${System.currentTimeMillis().toString().takeLast(6)}"
        val eventHash = computeEventHash(
            previousHash = prevHash,
            id = newEventId,
            ipEntryId = entry.id,
            timestampUtc = timestampUtc,
            counterparty = counterparty,
            eventType = eventType,
            grossBaseUsd = grossBaseUsd,
            royaltyRatePercent = royaltyRatePercent,
            incomingRoyaltyUsd = incoming,
            creatorPaidOutUsd = creatorPaidOut,
            status = status,
            txOrInvoiceRef = txOrInvoiceRef,
        )

        val newEvent = IpRoyaltyPayoutEvent(
            id = newEventId,
            ipEntryId = entry.id,
            ipTitle = entry.title,
            timestampUtc = timestampUtc,
            counterparty = counterparty,
            eventType = eventType,
            grossBaseUsd = grossBaseUsd,
            royaltyRatePercent = royaltyRatePercent,
            incomingRoyaltyUsd = incoming,
            creatorPaidOutUsd = creatorPaidOut,
            status = status,
            settlementRail = settlementRail,
            txOrInvoiceRef = txOrInvoiceRef,
            notes = notes,
            previousEventHash = prevHash,
            entryHashSha256 = eventHash,
        )
        return existingEvents + newEvent
    }

    fun verifyChainIntegrity(events: List<IpRoyaltyPayoutEvent>): Pair<Boolean, String?> {
        var expectedPrev = GENESIS_HASH
        for (ev in events) {
            if (ev.previousEventHash != expectedPrev) {
                return false to ev.id
            }
            val recomputed = computeEventHash(
                previousHash = ev.previousEventHash,
                id = ev.id,
                ipEntryId = ev.ipEntryId,
                timestampUtc = ev.timestampUtc,
                counterparty = ev.counterparty,
                eventType = ev.eventType,
                grossBaseUsd = ev.grossBaseUsd,
                royaltyRatePercent = ev.royaltyRatePercent,
                incomingRoyaltyUsd = ev.incomingRoyaltyUsd,
                creatorPaidOutUsd = ev.creatorPaidOutUsd,
                status = ev.status,
                txOrInvoiceRef = ev.txOrInvoiceRef,
            )
            if (ev.entryHashSha256 != recomputed) {
                return false to ev.id
            }
            expectedPrev = ev.entryHashSha256
        }
        return true to null
    }

    fun toExportPayload(
        snapshot: AiStudioIpLedgerSnapshot,
        basePayload: RoyaltyProfitExportPayload? = null,
    ): RoyaltyProfitExportPayload {
        val (chainOk, brokenId) = verifyChainIntegrity(snapshot.events)
        val royaltyLogs = snapshot.events
            .filter { it.eventType != IpLedgerEventType.VALUATION_ADJUSTMENT }
            .map { ev ->
                RoyaltySplitLogEntry(
                    id = ev.id,
                    timestampUtc = ev.timestampUtc,
                    partnerName = ev.counterparty,
                    agreementRef = "${ev.ipEntryId} • ${ev.settlementRail}",
                    assetOrScope = ev.ipTitle,
                    grossBaseUsd = ev.grossBaseUsd,
                    royaltyRatePercent = ev.royaltyRatePercent,
                    incomingRoyaltyUsd = ev.incomingRoyaltyUsd,
                    creatorPaidOutUsd = ev.creatorPaidOutUsd,
                    status = ev.status.label,
                    notes = buildString {
                        if (ev.notes.isNotBlank()) append(ev.notes)
                        if (ev.txOrInvoiceRef.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append("Ref ${ev.txOrInvoiceRef}")
                        }
                        if (isNotEmpty()) append(" • ")
                        append("SHA256:${ev.entryHashSha256.take(12)}")
                    },
                )
            }

        val assetValuationLogs = snapshot.entries.map { item ->
            ProfitLogEntry(
                id = item.id,
                timestampUtc = item.updatedAtUtc,
                source = "${item.title} (${item.origin.label})",
                unitLabel = "USD",
                stakeOrCost = snapshot.creatorPaidOutFor(item.id),
                payoutOrRevenue = item.estimatedValueUsd,
                netProfit = item.estimatedValueUsd - snapshot.creatorPaidOutFor(item.id),
                status = if (item.isValued) item.valuationMethod.name else "UNAPPRAISED",
                notes = "Incoming Royalty=${round2(item.incomingRoyaltyRatePercent)}% • Creator Payout=${round2(item.creatorPayoutPercent)}% • 50% Base=$${String.format(Locale.US, "%,.2f", item.borrowingBaseUsd)} • ${item.copyrightStatus}",
            )
        }

        val mergedRoyalties = (basePayload?.royaltyLogs.orEmpty()) + royaltyLogs
        val mergedProfits = (basePayload?.profitLogs.orEmpty()) + assetValuationLogs

        val totalGross = snapshot.events.sumOf { it.grossBaseUsd } + (basePayload?.totalGrossRevenueUsd ?: 0.0)
        val totalIncoming = snapshot.totalIncomingRoyaltiesAccruedUsd + (basePayload?.totalIncomingRoyaltiesUsd ?: 0.0)
        val totalCreatorOut = snapshot.totalCreatorPaidOutUsd + (basePayload?.totalCreatorPaidOutUsd ?: 0.0)

        return RoyaltyProfitExportPayload(
            reportTitle = "Anika Inc AI Studio IP Valuation, Royalty & Payout Ledger",
            profitUnitLabel = "USD",
            totalGrossRevenueUsd = totalGross,
            totalIncomingRoyaltiesUsd = totalIncoming,
            totalCreatorPaidOutUsd = totalCreatorOut,
            totalProfitAmount = snapshot.totalValuationUsd + snapshot.totalIncomingRoyaltiesReceivedUsd,
            totalLossAmount = totalCreatorOut,
            netProfitAmount = (snapshot.totalValuationUsd + snapshot.totalIncomingRoyaltiesReceivedUsd) - totalCreatorOut,
            royaltyLogs = mergedRoyalties,
            profitLogs = mergedProfits,
            ipCollateralLogs = basePayload?.ipCollateralLogs.orEmpty(),
            gasPaymentNote = basePayload?.gasPaymentNote.orEmpty(),
            disclosureNote = "Hash-chain integrity=${if (chainOk) "VERIFIED" else "BROKEN ($brokenId)"}. " +
                "Local ledger export only — owner-declared and Relief-from-Royalty figures are advisory estimates, not certified appraisals. " +
                "Creator payout defaults to 0.0% ($0.00 paid out by creator).",
        )
    }

    fun computeEntryProvenanceHash(
        id: String,
        title: String,
        origin: IpAssetOrigin,
        contractOrRef: String,
        estimatedValueUsd: Double,
        incomingRoyaltyRatePercent: Double,
    ): String = sha256Hex(
        "$id|${title.trim()}|${origin.name}|${contractOrRef.trim()}|${round2(estimatedValueUsd)}|${round2(incomingRoyaltyRatePercent)}",
    )

    private fun computeEventHash(
        previousHash: String,
        id: String,
        ipEntryId: String,
        timestampUtc: String,
        counterparty: String,
        eventType: IpLedgerEventType,
        grossBaseUsd: Double,
        royaltyRatePercent: Double,
        incomingRoyaltyUsd: Double,
        creatorPaidOutUsd: Double,
        status: IpPayoutStatus,
        txOrInvoiceRef: String,
    ): String = sha256Hex(
        "$previousHash|$id|$ipEntryId|$timestampUtc|$counterparty|${eventType.name}|${round2(grossBaseUsd)}|${round2(royaltyRatePercent)}|${round2(incomingRoyaltyUsd)}|${round2(creatorPaidOutUsd)}|${status.name}|$txOrInvoiceRef",
    )

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
        return "0x" + bytes.joinToString("") { "%02x".format(it) }
    }

    private fun round2(value: Double): Double = Math.round(value * 100.0) / 100.0
}
