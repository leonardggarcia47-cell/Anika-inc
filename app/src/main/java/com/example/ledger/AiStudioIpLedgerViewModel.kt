package com.example.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.export.RoyaltyProfitExportPayload
import com.example.platform.InMemoryModulePermissionStore
import com.example.platform.ModulePermissionStore
import com.example.platform.PlatformModuleId
import com.example.tokenization.TokenizedAssetDraft
import com.example.web3.IpCollateralWalletRecord
import com.example.web3.Web3IpCollateralProtocol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

class AiStudioIpLedgerViewModel(
    private val store: AiStudioIpLedgerStore = InMemoryAiStudioIpLedgerStore(),
    private val modulePermissionStore: ModulePermissionStore = InMemoryModulePermissionStore(),
) : ViewModel() {

    private val initialSnapshot = store.load()
    private val initialIntegrity = AiStudioIpLedgerEngine.verifyChainIntegrity(initialSnapshot.events)

    private val _state = MutableStateFlow(
        AiStudioIpLedgerUiState(
            snapshot = initialSnapshot,
            chainIntegrityValid = initialIntegrity.first,
            brokenChainEventId = initialIntegrity.second,
            statusMessage = "Loaded ${initialSnapshot.entries.size} AI Studio IP assets • ${initialSnapshot.events.size} royalty/payout events • 0.0% default creator payout.",
        ),
    )
    val state: StateFlow<AiStudioIpLedgerUiState> = _state.asStateFlow()

    fun selectTab(tab: IpLedgerTab) {
        _state.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun setStatusMessage(msg: String) {
        _state.update { it.copy(statusMessage = msg, errorMessage = null) }
    }

    private fun enforceAccess(requiresWrite: Boolean): Boolean {
        val check = modulePermissionStore.ensureModuleAccess(
            moduleId = PlatformModuleId.TOKENIZE,
            requiresWrite = requiresWrite,
        )
        return check.fold(
            onSuccess = { true },
            onFailure = { err ->
                _state.update {
                    it.copy(errorMessage = err.message ?: "Module permission required for IP Ledger.")
                }
                false
            },
        )
    }

    fun reloadFromStore() {
        val next = store.load()
        val (valid, brokenId) = AiStudioIpLedgerEngine.verifyChainIntegrity(next.events)
        _state.update {
            it.copy(
                snapshot = next,
                chainIntegrityValid = valid,
                brokenChainEventId = brokenId,
                errorMessage = null,
                statusMessage = "Reloaded AI Studio IP Ledger (${next.entries.size} assets, ${next.events.size} events).",
            )
        }
    }

    fun resetLedgerToDefaults() {
        if (!enforceAccess(requiresWrite = true)) return
        val next = AiStudioIpLedgerSnapshot(
            entries = AiStudioIpLedgerEngine.defaultAiStudioIpEntries(),
            events = emptyList(),
        )
        store.save(next)
        _state.update {
            it.copy(
                snapshot = next,
                chainIntegrityValid = true,
                brokenChainEventId = null,
                errorMessage = null,
                statusMessage = "Reset IP Ledger to ${next.entries.size} AI Studio baseline assets ($0.00 payouts).",
            )
        }
    }

    fun syncFromWorkspace(
        drafts: List<TokenizedAssetDraft>,
        collateralRecords: List<IpCollateralWalletRecord>,
    ): Int {
        if (!enforceAccess(requiresWrite = true)) return 0
        val current = _state.value.snapshot
        val (merged, count) = AiStudioIpLedgerEngine.syncWorkspaceAssets(
            existing = current.entries,
            drafts = drafts,
            collateralRecords = collateralRecords,
        )
        val next = current.copy(entries = merged)
        store.save(next)
        _state.update {
            it.copy(
                snapshot = next,
                errorMessage = null,
                statusMessage = if (count > 0) {
                    "Synced $count new/updated IP item(s) from Tokenization Studio & Collateral Wallet."
                } else {
                    "AI Studio IP Ledger is already up to date with your workspace (${merged.size} assets)."
                },
            )
        }
        return count
    }

    fun addIpEntry(
        title: String,
        description: String,
        origin: IpAssetOrigin,
        contractOrRef: String,
        tokenStandard: String,
        valuationMethod: IpValuationMethod,
        estimatedValueUsd: Double,
        incomingRoyaltyPercent: Double,
        copyrightStatus: String,
    ): Boolean {
        if (!enforceAccess(requiresWrite = true)) return false
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _state.update { it.copy(errorMessage = "Enter a title for the new AI Studio IP asset.") }
            return false
        }
        if (!estimatedValueUsd.isFinite() || estimatedValueUsd < 0.0) {
            _state.update { it.copy(errorMessage = "Estimated value USD cannot be negative.") }
            return false
        }
        val safeRoyalty = incomingRoyaltyPercent.coerceIn(0.0, 100.0)
        val id = "AIP-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val nowUtc = Web3IpCollateralProtocol.nowIsoUtc()
        val entry = AiStudioIpLedgerEntry(
            id = id,
            title = cleanTitle,
            description = description.trim().ifBlank { "Created inside Anika Inc AI Studio workspace." },
            origin = origin,
            sourceModule = "AI Studio • ${origin.label}",
            createdOnAiStudioUtc = nowUtc,
            updatedAtUtc = nowUtc,
            contractOrRef = contractOrRef.trim(),
            tokenStandard = tokenStandard.trim().ifBlank { "OFF-CHAIN DEED" },
            valuationMethod = valuationMethod,
            estimatedValueUsd = estimatedValueUsd,
            incomingRoyaltyRatePercent = safeRoyalty,
            creatorPayoutPercent = 100.0,
            copyrightStatus = copyrightStatus.trim().ifBlank { "Hybrid AI-Assisted / Trade Secret" },
            provenanceSha256 = AiStudioIpLedgerEngine.computeEntryProvenanceHash(
                id = id,
                title = cleanTitle,
                origin = origin,
                contractOrRef = contractOrRef.trim(),
                estimatedValueUsd = estimatedValueUsd,
                incomingRoyaltyRatePercent = safeRoyalty,
            ),
        )
        val current = _state.value.snapshot
        val next = current.copy(entries = listOf(entry) + current.entries)
        store.save(next)
        _state.update {
            it.copy(
                snapshot = next,
                errorMessage = null,
                statusMessage = "Logged '$cleanTitle' ($id) • Incoming royalty ${String.format(Locale.US, "%.2f", safeRoyalty)}% • Creator Payout: 100%.",
            )
        }
        return true
    }

    fun updateEntryValuation(
        entryId: String,
        newValueUsd: Double,
        method: IpValuationMethod,
        incomingRoyaltyPercent: Double,
        note: String = "",
    ): Boolean {
        if (!enforceAccess(requiresWrite = true)) return false
        if (!newValueUsd.isFinite() || newValueUsd < 0.0) {
            _state.update { it.copy(errorMessage = "Valuation USD cannot be negative.") }
            return false
        }
        val current = _state.value.snapshot
        val target = current.entries.firstOrNull { it.id == entryId } ?: return false
        val safeRoyalty = incomingRoyaltyPercent.coerceIn(0.0, 100.0)
        val nowUtc = Web3IpCollateralProtocol.nowIsoUtc()
        val updatedEntry = target.copy(
            estimatedValueUsd = newValueUsd,
            valuationMethod = method,
            incomingRoyaltyRatePercent = safeRoyalty,
            updatedAtUtc = nowUtc,
            provenanceSha256 = AiStudioIpLedgerEngine.computeEntryProvenanceHash(
                id = target.id,
                title = target.title,
                origin = target.origin,
                contractOrRef = target.contractOrRef,
                estimatedValueUsd = newValueUsd,
                incomingRoyaltyRatePercent = safeRoyalty,
            ),
        )
        val nextEntries = current.entries.map { if (it.id == entryId) updatedEntry else it }
        val nextEvents = AiStudioIpLedgerEngine.appendEvent(
            existingEvents = current.events,
            entry = updatedEntry,
            counterparty = "Owner Valuation Update",
            eventType = IpLedgerEventType.VALUATION_ADJUSTMENT,
            grossBaseUsd = newValueUsd,
            royaltyRatePercent = safeRoyalty,
            status = IpPayoutStatus.WAIVED_0_PERCENT,
            notes = note.ifBlank { "Updated via ${method.label} (creator payout 0.0%)." },
            timestampUtc = nowUtc,
        )
        val next = AiStudioIpLedgerSnapshot(entries = nextEntries, events = nextEvents)
        persistAndVerify(
            next = next,
            message = "Updated valuation for ${target.title} to $${String.format(Locale.US, "%,.2f", newValueUsd)} (${method.label}).",
        )
        return true
    }

    fun applyReliefFromRoyaltyValuation(
        entryId: String,
        annualProjectedRevenueUsd: Double,
        royaltyRatePercent: Double,
        discountRatePercent: Double,
        usefulLifeYears: Int,
    ): ReliefFromRoyaltyResult? {
        if (!enforceAccess(requiresWrite = true)) return null
        return runCatching {
            AiStudioIpLedgerEngine.calculateReliefFromRoyalty(
                annualProjectedRevenueUsd = annualProjectedRevenueUsd,
                royaltyRatePercent = royaltyRatePercent,
                discountRatePercent = discountRatePercent,
                usefulLifeYears = usefulLifeYears,
            )
        }.fold(
            onSuccess = { calc ->
                val current = _state.value.snapshot
                val target = current.entries.firstOrNull { it.id == entryId } ?: return null
                val updated = target.copy(
                    estimatedValueUsd = calc.presentValueUsd,
                    aiAdvisoryValueUsd = calc.presentValueUsd,
                    valuationMethod = IpValuationMethod.RELIEF_FROM_ROYALTY,
                    incomingRoyaltyRatePercent = calc.royaltyRatePercent,
                    updatedAtUtc = Web3IpCollateralProtocol.nowIsoUtc(),
                )
                val nextEntries = current.entries.map { if (it.id == entryId) updated else it }
                val nextEvents = AiStudioIpLedgerEngine.appendEvent(
                    existingEvents = current.events,
                    entry = updated,
                    counterparty = "Relief-from-Royalty Calculator",
                    eventType = IpLedgerEventType.VALUATION_ADJUSTMENT,
                    grossBaseUsd = calc.presentValueUsd,
                    royaltyRatePercent = calc.royaltyRatePercent,
                    status = IpPayoutStatus.WAIVED_0_PERCENT,
                    notes = "Advisory PV (${calc.usefulLifeYears}y @ ${calc.discountRatePercent}% discount, $${calc.annualProjectedRevenueUsd}/yr base).",
                )
                persistAndVerify(
                    next = AiStudioIpLedgerSnapshot(entries = nextEntries, events = nextEvents),
                    message = "Applied Relief-from-Royalty estimate $${String.format(Locale.US, "%,.2f", calc.presentValueUsd)} to ${target.title}.",
                )
                calc
            },
            onFailure = { err ->
                _state.update { it.copy(errorMessage = err.message ?: "Unable to calculate valuation.") }
                null
            },
        )
    }

    fun recordRoyaltyOrPayoutEvent(
        entryId: String,
        counterparty: String,
        eventType: IpLedgerEventType,
        grossBaseUsd: Double,
        royaltyRatePercent: Double,
        explicitAmountUsd: Double? = null,
        settlementRail: String = "Base Mainnet (USDC)",
        txOrInvoiceRef: String = "",
        status: IpPayoutStatus = when (eventType) {
            IpLedgerEventType.ROYALTY_ACCRUED -> IpPayoutStatus.PENDING_PARTNER
            IpLedgerEventType.PARTNER_PAYOUT_RECEIVED -> IpPayoutStatus.RECEIVED_OFFCHAIN
            IpLedgerEventType.CREATOR_PAYOUT_RECORDED -> IpPayoutStatus.RECEIVED_OFFCHAIN
            IpLedgerEventType.VALUATION_ADJUSTMENT -> IpPayoutStatus.WAIVED_0_PERCENT
        },
        notes: String = "",
    ): Boolean {
        if (!enforceAccess(requiresWrite = true)) return false
        val current = _state.value.snapshot
        val target = current.entries.firstOrNull { it.id == entryId }
        if (target == null) {
            _state.update { it.copy(errorMessage = "Select an IP asset first.") }
            return false
        }
        val checkAmt = explicitAmountUsd ?: (grossBaseUsd * (royaltyRatePercent / 100.0))
        if (!checkAmt.isFinite() || checkAmt < 0.0 || !grossBaseUsd.isFinite() || grossBaseUsd < 0.0) {
            _state.update { it.copy(errorMessage = "Dollar amounts must be non-negative.") }
            return false
        }
        val nextEvents = AiStudioIpLedgerEngine.appendEvent(
            existingEvents = current.events,
            entry = target,
            counterparty = counterparty,
            eventType = eventType,
            grossBaseUsd = grossBaseUsd,
            royaltyRatePercent = royaltyRatePercent,
            explicitAmountUsd = explicitAmountUsd,
            settlementRail = settlementRail,
            txOrInvoiceRef = txOrInvoiceRef,
            status = status,
            notes = notes,
        )
        val created = nextEvents.last()
        persistAndVerify(
            next = current.copy(events = nextEvents),
            message = "Logged ${eventType.label} for ${target.title}: In=$${String.format(Locale.US, "%,.2f", created.incomingRoyaltyUsd)} | Creator Out=$${String.format(Locale.US, "%,.2f", created.creatorPaidOutUsd)}.",
        )
        return true
    }

    fun removeEntry(entryId: String) {
        if (!enforceAccess(requiresWrite = true)) return
        val current = _state.value.snapshot
        val next = current.copy(
            entries = current.entries.filterNot { it.id == entryId },
        )
        store.save(next)
        _state.update {
            it.copy(
                snapshot = next,
                statusMessage = "Removed IP entry from register (append-only royalty audit trail preserved).",
            )
        }
    }

    fun buildExportPayload(basePayload: RoyaltyProfitExportPayload? = null): RoyaltyProfitExportPayload =
        AiStudioIpLedgerEngine.toExportPayload(_state.value.snapshot, basePayload)

    fun verifyIntegrity() {
        val (valid, brokenId) = AiStudioIpLedgerEngine.verifyChainIntegrity(_state.value.snapshot.events)
        _state.update {
            it.copy(
                chainIntegrityValid = valid,
                brokenChainEventId = brokenId,
                statusMessage = if (valid) {
                    "SHA-256 audit chain verified across ${_state.value.snapshot.events.size} ledger event(s)."
                } else {
                    "Audit chain mismatch detected at event $brokenId."
                },
                errorMessage = if (valid) null else "Hash-chain integrity check failed at $brokenId.",
            )
        }
    }

    private fun persistAndVerify(next: AiStudioIpLedgerSnapshot, message: String) {
        store.save(next)
        val (valid, brokenId) = AiStudioIpLedgerEngine.verifyChainIntegrity(next.events)
        _state.update {
            it.copy(
                snapshot = next,
                chainIntegrityValid = valid,
                brokenChainEventId = brokenId,
                statusMessage = message,
                errorMessage = if (valid) null else "Hash-chain warning at $brokenId.",
            )
        }
    }

    class Factory(
        private val store: AiStudioIpLedgerStore,
        private val modulePermissionStore: ModulePermissionStore = InMemoryModulePermissionStore(),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AiStudioIpLedgerViewModel(
                store = store,
                modulePermissionStore = modulePermissionStore,
            ) as T
        }
    }
}
