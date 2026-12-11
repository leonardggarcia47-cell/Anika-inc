package com.example.finos

import com.example.data.local.AnikaFinOsDao
import com.example.data.model.FinOsCustomerEntity
import com.example.data.model.FinOsEntityAccountEntity
import com.example.data.model.FinOsInvoiceEntity
import com.example.data.model.FinOsRailKind
import com.example.data.model.FinOsSubscriptionEntity
import com.example.data.model.FinOsTreasuryAccountEntity
import com.example.data.model.UniversalTransactionEntity
import com.example.wallet.LeonardGarciaRegistry
import kotlinx.coroutines.flow.Flow

/**
 * 01. ANIKA Banking & Treasury Engine
 * Multi-entity hierarchy, internal ledger transfers, cash position monitoring,
 * and honest external bank connectivity separation (`INTERNAL_LEDGER` vs `EXTERNAL_BANK_RAIL`).
 */
class AnikaBankingAndTreasuryEngine(
    private val dao: AnikaFinOsDao,
    private val txEngine: UniversalTransactionEngine,
) {
    val entitiesFlow: Flow<List<FinOsEntityAccountEntity>> = dao.observeEntities()
    val accountsFlow: Flow<List<FinOsTreasuryAccountEntity>> = dao.observeTreasuryAccounts()

    suspend fun ensureSeeded(nowMs: Long, nowUtc: String) {
        if (dao.getEntitiesOnce().isEmpty()) {
            dao.upsertEntities(
                listOf(
                    FinOsEntityAccountEntity(
                        entityId = "ENT-ANIKA-INC",
                        legalName = "ANIKA INCORPORATED",
                        entityType = "C-CORP",
                        parentEntityId = "ROOT",
                        jurisdictionCode = "US-WA",
                        taxIdStatus = "EIN_PREPARED_LOCAL",
                        primaryTreasuryAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsEntityAccountEntity(
                        entityId = "ENT-GARCIA-SOUNDS",
                        legalName = "GARCIA SOUNDS PUBLISHING & MASTERS",
                        entityType = "LLC",
                        parentEntityId = "ENT-ANIKA-INC",
                        jurisdictionCode = "US-WA",
                        taxIdStatus = "OPERATING_DIVISION",
                        primaryTreasuryAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsEntityAccountEntity(
                        entityId = "ENT-ANIKA-CAPITAL",
                        legalName = "ANIKA CAPITAL & IP FINANCING",
                        entityType = "LLC",
                        parentEntityId = "ENT-ANIKA-INC",
                        jurisdictionCode = "US-WA",
                        taxIdStatus = "INTERNAL_CREDIT_DESK",
                        primaryTreasuryAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsEntityAccountEntity(
                        entityId = "ENT-IP-LIQUIDATOR",
                        legalName = "IP-LIQUIDATOR COLLATERAL TRUST",
                        entityType = "TRUST",
                        parentEntityId = "ENT-ANIKA-INC",
                        jurisdictionCode = "US-WA",
                        taxIdStatus = "COLLATERAL_CUSTODY",
                        primaryTreasuryAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                ),
            )
        }

        if (dao.getTreasuryAccountsOnce().isEmpty()) {
            val bankCreds = FinOsCredentialProvider.resolveBankRail()
            dao.upsertTreasuryAccounts(
                listOf(
                    FinOsTreasuryAccountEntity(
                        accountId = "ACCT-ANIKA-OP-INT",
                        entityId = "ENT-ANIKA-INC",
                        accountName = "ANIKA Operating Ledger (Internal)",
                        accountClass = "OPERATING_CASH",
                        railKind = FinOsRailKind.INTERNAL_LEDGER.name,
                        externalProviderName = "ANIKA Core Treasury",
                        maskedAccountRef = "INT-ANK-0001",
                        balanceCents = 250_000_00L, // $250,000 internal ledger operating allocation
                        connectionStatus = "INTERNAL_OPERATIONAL",
                        lastSyncedUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsTreasuryAccountEntity(
                        accountId = "ACCT-GARCIA-ROY-INT",
                        entityId = "ENT-GARCIA-SOUNDS",
                        accountName = "Garcia Sounds Royalty Ledger (Internal)",
                        accountClass = "OPERATING_CASH",
                        railKind = FinOsRailKind.INTERNAL_LEDGER.name,
                        externalProviderName = "ANIKA Core Treasury",
                        maskedAccountRef = "INT-GS-0002",
                        balanceCents = 85_000_00L,
                        connectionStatus = "INTERNAL_OPERATIONAL",
                        lastSyncedUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsTreasuryAccountEntity(
                        accountId = "ACCT-CAP-RES-INT",
                        entityId = "ENT-ANIKA-CAPITAL",
                        accountName = "ANIKA CAPITAL Lending Reserve (Internal)",
                        accountClass = "TREASURY_RESERVE",
                        railKind = FinOsRailKind.INTERNAL_LEDGER.name,
                        externalProviderName = "ANIKA Core Treasury",
                        maskedAccountRef = "INT-CAP-0003",
                        balanceCents = 500_000_00L,
                        connectionStatus = "INTERNAL_OPERATIONAL",
                        lastSyncedUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsTreasuryAccountEntity(
                        accountId = "ACCT-IP-ESCROW-INT",
                        entityId = "ENT-IP-LIQUIDATOR",
                        accountName = "IP-LIQUIDATOR Collateral Escrow",
                        accountClass = "ESCROW_VAULT",
                        railKind = FinOsRailKind.INTERNAL_LEDGER.name,
                        externalProviderName = "ANIKA Core Treasury",
                        maskedAccountRef = "INT-IPL-0004",
                        balanceCents = 120_000_00L,
                        connectionStatus = "INTERNAL_OPERATIONAL",
                        lastSyncedUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsTreasuryAccountEntity(
                        accountId = "ACCT-EXT-FEDNOW-BANK",
                        entityId = "ENT-ANIKA-INC",
                        accountName = "External Commercial Bank (ACH / FedNow Rail)",
                        accountClass = "EXTERNAL_BANK_LINK",
                        railKind = FinOsRailKind.EXTERNAL_BANK_RAIL.name,
                        externalProviderName = "Authorized Bank API (Secrets Required)",
                        maskedAccountRef = "EXT-PENDING",
                        balanceCents = 0L, // Never invent external bank balances
                        connectionStatus = if (bankCreds.isConfigured) "CONNECTED" else "CONFIGURATION_REQUIRED",
                        lastSyncedUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                ),
            )
        }
    }

    suspend fun createEntity(
        legalName: String,
        entityType: String,
        jurisdictionCode: String,
        parentEntityId: String = "ENT-ANIKA-INC",
    ): Result<FinOsEntityAccountEntity> {
        val cleanName = legalName.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Entity legal name is required."))
        }
        val nowMs = System.currentTimeMillis()
        val nowUtc = txEngine.nowIsoUtc()
        val entity = FinOsEntityAccountEntity(
            entityId = txEngine.shortId("ENT"),
            legalName = cleanName,
            entityType = entityType.trim().ifBlank { "LLC" },
            parentEntityId = parentEntityId,
            jurisdictionCode = jurisdictionCode.trim().ifBlank { "US-WA" },
            taxIdStatus = "REGISTERED_INTERNAL",
            primaryTreasuryAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        val acct = FinOsTreasuryAccountEntity(
            accountId = txEngine.shortId("ACCT"),
            entityId = entity.entityId,
            accountName = "$cleanName Operating Ledger (Internal)",
            accountClass = "OPERATING_CASH",
            railKind = FinOsRailKind.INTERNAL_LEDGER.name,
            externalProviderName = "ANIKA Core Treasury",
            maskedAccountRef = "INT-${entity.entityId.takeLast(4)}",
            balanceCents = 0L,
            connectionStatus = "INTERNAL_OPERATIONAL",
            lastSyncedUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertEntities(listOf(entity))
        dao.upsertTreasuryAccount(acct)
        return Result.success(entity)
    }

    suspend fun executeTreasuryTransfer(
        sourceAccountId: String,
        destinationAccountId: String,
        amountUsd: Double,
        memo: String,
        idempotencyKey: String = "TRF-${sourceAccountId}-${destinationAccountId}-${System.currentTimeMillis()}",
        mfaVerified: Boolean = true,
    ): Result<UniversalTransactionEntity> {
        val cents = Math.round(amountUsd * 100.0)
        if (cents <= 0L) return Result.failure(IllegalArgumentException("Transfer amount must be > $0.00."))
        if (sourceAccountId == destinationAccountId) {
            return Result.failure(IllegalArgumentException("Source and destination accounts must differ."))
        }
        val src = dao.getTreasuryAccountById(sourceAccountId)
            ?: return Result.failure(IllegalArgumentException("Source account $sourceAccountId not found."))
        val dst = dao.getTreasuryAccountById(destinationAccountId)
            ?: return Result.failure(IllegalArgumentException("Destination account $destinationAccountId not found."))

        val availableCents = src.balanceCents - src.reservedCents
        if (src.railKind == FinOsRailKind.INTERNAL_LEDGER.name && availableCents < cents) {
            return Result.failure(IllegalStateException("Insufficient available balance in ${src.accountName} (avail $${availableCents / 100.0})."))
        }

        val rail = if (src.railKind == FinOsRailKind.EXTERNAL_BANK_RAIL.name || dst.railKind == FinOsRailKind.EXTERNAL_BANK_RAIL.name) {
            FinOsRailKind.EXTERNAL_BANK_RAIL
        } else {
            FinOsRailKind.INTERNAL_LEDGER
        }

        val txRes = txEngine.executeTransaction(
            idempotencyKey = idempotencyKey,
            originatingEntityId = src.entityId,
            counterparty = dst.accountName,
            txCategory = if (src.entityId == dst.entityId) "INTERNAL_TREASURY_TRANSFER" else "INTERCOMPANY_TRANSFER",
            amountCents = cents,
            sourceAccountId = src.accountId,
            destinationAccountId = dst.accountId,
            railKind = rail,
            executionProvider = if (rail == FinOsRailKind.INTERNAL_LEDGER) "ANIKA_INTERNAL_TREASURY" else dst.externalProviderName,
            requiresFounderGate = true,
            mfaVerified = mfaVerified,
            debitAccountName = "Cash — ${dst.accountName}",
            creditAccountName = "Cash — ${src.accountName}",
            linkedRecordIdsCsv = "${src.entityId},${dst.entityId}",
            memo = memo.ifBlank { "Treasury transfer ${src.maskedAccountRef} -> ${dst.maskedAccountRef}" },
        )

        if (txRes.isSuccess) {
            val nowMs = System.currentTimeMillis()
            val nowUtc = txEngine.nowIsoUtc()
            dao.upsertTreasuryAccount(src.copy(balanceCents = src.balanceCents - cents, lastSyncedUtc = nowUtc, updatedAtEpochMs = nowMs))
            dao.upsertTreasuryAccount(dst.copy(balanceCents = dst.balanceCents + cents, lastSyncedUtc = nowUtc, updatedAtEpochMs = nowMs))
        }
        return txRes
    }
}

/**
 * 02. ANIKA Commerce & Revenue Engine
 * Customers, pricing plans, subscriptions, usage metering, invoicing,
 * credits/discounts, refunds, renewals, and deferred-vs-recognized revenue.
 */
class AnikaCommerceAndRevenueEngine(
    private val dao: AnikaFinOsDao,
    private val txEngine: UniversalTransactionEngine,
) {
    val customersFlow: Flow<List<FinOsCustomerEntity>> = dao.observeCustomers()
    val subscriptionsFlow: Flow<List<FinOsSubscriptionEntity>> = dao.observeSubscriptions()
    val invoicesFlow: Flow<List<FinOsInvoiceEntity>> = dao.observeInvoices()

    suspend fun ensureSeeded(nowMs: Long, nowUtc: String) {
        if (dao.getCustomersOnce().isEmpty()) {
            dao.upsertCustomers(
                listOf(
                    FinOsCustomerEntity(
                        customerId = "CUST-SYNTH-MEDIA",
                        entityId = "ENT-GARCIA-SOUNDS",
                        displayName = "Cascade Sync Licensing Partners",
                        email = "licensing@cascadesync.example",
                        customerType = "ENTERPRISE_LICENSEE",
                        status = "ACTIVE",
                        lifetimeBilledCents = 4800_00L,
                        lifetimePaidCents = 4800_00L,
                        createdAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsCustomerEntity(
                        customerId = "CUST-APEX-DEV",
                        entityId = "ENT-ANIKA-INC",
                        displayName = "Apex Autonomous Studio Client",
                        email = "billing@apexstudio.example",
                        customerType = "SUBSCRIBER",
                        status = "ACTIVE",
                        lifetimeBilledCents = 1500_00L,
                        lifetimePaidCents = 1500_00L,
                        createdAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                ),
            )
        }

        if (dao.getSubscriptionsOnce().isEmpty()) {
            dao.upsertSubscriptions(
                listOf(
                    FinOsSubscriptionEntity(
                        subscriptionId = "SUB-GS-PRO-01",
                        entityId = "ENT-GARCIA-SOUNDS",
                        customerId = "CUST-SYNTH-MEDIA",
                        customerName = "Cascade Sync Licensing Partners",
                        planName = "Garcia Sounds Master Sync Catalog License",
                        businessLine = "GARCIA_SOUNDS",
                        billingInterval = "MONTHLY",
                        basePriceCents = 1200_00L,
                        usageUnitLabel = "Broadcast Streams",
                        meteredUnitsCurrentPeriod = 240L,
                        perUnitCents = 150L,
                        recognizedRevenueCents = 4800_00L,
                        deferredRevenueCents = 1200_00L,
                        status = "ACTIVE",
                        nextRenewalUtc = "2027-01-11T00:00:00Z",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsSubscriptionEntity(
                        subscriptionId = "SUB-ANK-IP-02",
                        entityId = "ENT-ANIKA-INC",
                        customerId = "CUST-APEX-DEV",
                        customerName = "Apex Autonomous Studio Client",
                        planName = "ANIKA Enterprise IP & AI API Tier",
                        businessLine = "IP_LICENSING",
                        billingInterval = "MONTHLY",
                        basePriceCents = 500_00L,
                        usageUnitLabel = "API Metering Calls",
                        meteredUnitsCurrentPeriod = 1000L,
                        perUnitCents = 25L,
                        recognizedRevenueCents = 1500_00L,
                        deferredRevenueCents = 500_00L,
                        status = "ACTIVE",
                        nextRenewalUtc = "2027-01-15T00:00:00Z",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                ),
            )
        }
    }

    suspend fun createCustomer(
        displayName: String,
        email: String,
        entityId: String,
        customerType: String = "SUBSCRIBER",
    ): Result<FinOsCustomerEntity> {
        val clean = displayName.trim()
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Customer name required."))
        val nowMs = System.currentTimeMillis()
        val nowUtc = txEngine.nowIsoUtc()
        val cust = FinOsCustomerEntity(
            customerId = txEngine.shortId("CUST"),
            entityId = entityId,
            displayName = clean,
            email = email.trim(),
            customerType = customerType,
            status = "ACTIVE",
            createdAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertCustomer(cust)
        return Result.success(cust)
    }

    suspend fun createSubscription(
        entityId: String,
        customerId: String,
        planName: String,
        businessLine: String,
        monthlyPriceUsd: Double,
        perUnitUsageUsd: Double = 0.25,
    ): Result<FinOsSubscriptionEntity> {
        val cust = dao.getCustomerById(customerId)
            ?: return Result.failure(IllegalArgumentException("Customer $customerId not found."))
        val baseCents = Math.round(monthlyPriceUsd * 100.0)
        if (baseCents <= 0L) return Result.failure(IllegalArgumentException("Subscription base price must be > $0.00."))
        val nowMs = System.currentTimeMillis()
        val nowUtc = txEngine.nowIsoUtc()
        val sub = FinOsSubscriptionEntity(
            subscriptionId = txEngine.shortId("SUB"),
            entityId = entityId,
            customerId = customerId,
            customerName = cust.displayName,
            planName = planName.trim().ifBlank { "ANIKA Standard Plan" },
            businessLine = businessLine,
            billingInterval = "MONTHLY",
            basePriceCents = baseCents,
            perUnitCents = Math.round(perUnitUsageUsd * 100.0).coerceAtLeast(0L),
            status = "ACTIVE",
            nextRenewalUtc = "2027-01-15T00:00:00Z",
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertSubscription(sub)
        return Result.success(sub)
    }

    suspend fun recordUsageUnits(subscriptionId: String, unitsToAdd: Long): Result<FinOsSubscriptionEntity> {
        if (unitsToAdd <= 0L) return Result.failure(IllegalArgumentException("Usage units must be positive."))
        val sub = dao.getSubscriptionById(subscriptionId)
            ?: return Result.failure(IllegalArgumentException("Subscription $subscriptionId not found."))
        val updated = sub.copy(
            meteredUnitsCurrentPeriod = sub.meteredUnitsCurrentPeriod + unitsToAdd,
            updatedAtUtc = txEngine.nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertSubscription(updated)
        return Result.success(updated)
    }

    /**
     * Generates an invoice from recurring base price + metered usage minus discounts/credits,
     * collects payment via UniversalTransactionEngine, updates deferred/recognized revenue.
     */
    suspend fun issueAndSettleSubscriptionInvoice(
        subscriptionId: String,
        discountUsd: Double = 0.0,
        recognizeImmediately: Boolean = true,
    ): Result<FinOsInvoiceEntity> {
        val sub = dao.getSubscriptionById(subscriptionId)
            ?: return Result.failure(IllegalArgumentException("Subscription $subscriptionId not found."))
        val usageCents = sub.meteredUnitsCurrentPeriod * sub.perUnitCents
        val subtotalCents = sub.basePriceCents + usageCents
        val discountCents = Math.round(discountUsd.coerceAtLeast(0.0) * 100.0).coerceAtMost(subtotalCents)
        val totalCents = (subtotalCents - discountCents).coerceAtLeast(1L)
        val nowMs = System.currentTimeMillis()
        val nowUtc = txEngine.nowIsoUtc()
        val invId = txEngine.shortId("INV")

        val destAcct = if (sub.entityId == "ENT-GARCIA-SOUNDS") "ACCT-GARCIA-ROY-INT" else "ACCT-ANIKA-OP-INT"
        val creditAcct = if (recognizeImmediately) {
            "Operating Revenue — ${sub.businessLine}"
        } else {
            "Deferred Revenue Liability — ${sub.businessLine}"
        }

        val txRes = txEngine.executeTransaction(
            idempotencyKey = "INV-SETTLE-$invId",
            originatingEntityId = sub.entityId,
            counterparty = sub.customerName,
            txCategory = "COMMERCE_INVOICE_PAYMENT",
            amountCents = totalCents,
            destinationAccountId = destAcct,
            railKind = FinOsRailKind.INTERNAL_LEDGER,
            executionProvider = "ANIKA_COMMERCE_BILLING",
            requiresFounderGate = false,
            debitAccountName = "Cash — $destAcct",
            creditAccountName = creditAcct,
            linkedRecordIdsCsv = "${sub.subscriptionId},${sub.customerId},$invId",
            memo = "Invoice settlement for ${sub.planName} (${sub.meteredUnitsCurrentPeriod} usage units)",
        )
        val tx = txRes.getOrElse { return Result.failure(it) }

        // Credit operating account cash
        dao.getTreasuryAccountById(destAcct)?.let { acct ->
            dao.upsertTreasuryAccount(
                acct.copy(balanceCents = acct.balanceCents + totalCents, lastSyncedUtc = nowUtc, updatedAtEpochMs = nowMs),
            )
        }

        val recognized = if (recognizeImmediately) totalCents else 0L
        val deferred = if (recognizeImmediately) 0L else totalCents
        val invoice = FinOsInvoiceEntity(
            invoiceId = invId,
            entityId = sub.entityId,
            customerId = sub.customerId,
            subscriptionId = sub.subscriptionId,
            invoiceNumber = "ANK-${nowMs.toString().takeLast(6)}",
            description = "${sub.planName} + ${sub.meteredUnitsCurrentPeriod} ${sub.usageUnitLabel}",
            subtotalCents = subtotalCents,
            discountOrCreditCents = discountCents,
            totalCents = totalCents,
            revenueRecognizedCents = recognized,
            deferredRevenueCents = deferred,
            status = "PAID",
            universalTxId = tx.txId,
            issuedAtUtc = nowUtc,
            dueAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertInvoice(invoice)
        dao.upsertSubscription(
            sub.copy(
                recognizedRevenueCents = sub.recognizedRevenueCents + recognized,
                deferredRevenueCents = sub.deferredRevenueCents + deferred,
                meteredUnitsCurrentPeriod = 0L,
                status = "RENEWED",
                updatedAtUtc = nowUtc,
                updatedAtEpochMs = nowMs,
            ),
        )
        dao.getCustomerById(sub.customerId)?.let { c ->
            dao.upsertCustomer(
                c.copy(
                    lifetimeBilledCents = c.lifetimeBilledCents + totalCents,
                    lifetimePaidCents = c.lifetimePaidCents + totalCents,
                    updatedAtEpochMs = nowMs,
                ),
            )
        }
        return Result.success(invoice)
    }

    suspend fun recognizeDeferredRevenue(invoiceId: String): Result<FinOsInvoiceEntity> {
        val inv = dao.getInvoiceById(invoiceId)
            ?: return Result.failure(IllegalArgumentException("Invoice $invoiceId not found."))
        if (inv.deferredRevenueCents <= 0L) {
            return Result.failure(IllegalStateException("Invoice ${inv.invoiceNumber} has $0.00 deferred revenue remaining."))
        }
        val amountCents = inv.deferredRevenueCents
        txEngine.executeTransaction(
            idempotencyKey = "REV-REC-${inv.invoiceId}-${inv.updatedAtEpochMs}",
            originatingEntityId = inv.entityId,
            counterparty = inv.customerId,
            txCategory = "REVENUE_RECOGNITION",
            amountCents = amountCents,
            railKind = FinOsRailKind.INTERNAL_LEDGER,
            executionProvider = "ANIKA_REVENUE_ENGINE",
            requiresFounderGate = false,
            debitAccountName = "Deferred Revenue Liability",
            creditAccountName = "Operating Revenue — Recognized",
            linkedRecordIdsCsv = "${inv.invoiceId},${inv.subscriptionId}",
            memo = "Deferred revenue recognition for invoice ${inv.invoiceNumber}",
        ).getOrElse { return Result.failure(it) }

        val updated = inv.copy(
            revenueRecognizedCents = inv.revenueRecognizedCents + amountCents,
            deferredRevenueCents = 0L,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertInvoice(updated)
        return Result.success(updated)
    }

    suspend fun refundInvoice(invoiceId: String, refundAmountUsd: Double): Result<FinOsInvoiceEntity> {
        val inv = dao.getInvoiceById(invoiceId)
            ?: return Result.failure(IllegalArgumentException("Invoice $invoiceId not found."))
        val refundCents = Math.round(refundAmountUsd * 100.0)
        val refundableRemaining = inv.totalCents - inv.refundedCents
        if (refundCents <= 0L || refundCents > refundableRemaining) {
            return Result.failure(IllegalArgumentException("Invalid refund amount; max refundable is $${refundableRemaining / 100.0}."))
        }
        val sourceAcct = if (inv.entityId == "ENT-GARCIA-SOUNDS") "ACCT-GARCIA-ROY-INT" else "ACCT-ANIKA-OP-INT"
        val nowMs = System.currentTimeMillis()
        val nowUtc = txEngine.nowIsoUtc()

        txEngine.executeTransaction(
            idempotencyKey = "REFUND-${inv.invoiceId}-$refundCents-$nowMs",
            originatingEntityId = inv.entityId,
            counterparty = inv.customerId,
            txCategory = "COMMERCE_REFUND",
            amountCents = refundCents,
            sourceAccountId = sourceAcct,
            railKind = FinOsRailKind.INTERNAL_LEDGER,
            executionProvider = "ANIKA_COMMERCE_BILLING",
            requiresFounderGate = true,
            debitAccountName = "Sales Returns & Refunds",
            creditAccountName = "Cash — $sourceAcct",
            linkedRecordIdsCsv = inv.invoiceId,
            memo = "Refund on invoice ${inv.invoiceNumber}",
        ).getOrElse { return Result.failure(it) }

        dao.getTreasuryAccountById(sourceAcct)?.let { acct ->
            dao.upsertTreasuryAccount(
                acct.copy(balanceCents = (acct.balanceCents - refundCents).coerceAtLeast(0L), lastSyncedUtc = nowUtc, updatedAtEpochMs = nowMs),
            )
        }

        val newRefunded = inv.refundedCents + refundCents
        val updated = inv.copy(
            refundedCents = newRefunded,
            status = if (newRefunded >= inv.totalCents) "REFUNDED" else "PARTIAL_REFUND",
            updatedAtEpochMs = nowMs,
        )
        dao.upsertInvoice(updated)
        return Result.success(updated)
    }
}
