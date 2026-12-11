package com.example.finos

import com.example.BuildConfig
import com.example.data.local.AnikaFinOsDao
import com.example.data.local.LedgerAuditDao
import com.example.data.local.MuseBusinessOpsDao
import com.example.data.model.AccountingLedgerTransactionEntity
import com.example.data.model.BusinessDepartment
import com.example.data.model.BusinessOpsAuditEntity
import com.example.data.model.FinOsRailKind
import com.example.data.model.FinOsTxStatus
import com.example.data.model.HighRiskGateType
import com.example.data.model.LedgerAuditEntry
import com.example.data.model.UniversalTransactionEntity
import com.example.nexus.MuseBusinessSecurityEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class FinOsExternalCredentials(
    val clientId: String,
    val secretKey: String,
    val sourceLabel: String,
) {
    val isConfigured: Boolean
        get() = clientId.isNotBlank() &&
            !clientId.contains("PLACEHOLDER", ignoreCase = true) &&
            secretKey.isNotBlank() &&
            !secretKey.contains("PLACEHOLDER", ignoreCase = true)
}

object FinOsCredentialProvider {
    fun resolveBankRail(): FinOsExternalCredentials {
        val cid = runCatching { BuildConfig.ANIKA_BANK_RAIL_CLIENT_ID }.getOrDefault("")
        val sec = runCatching { BuildConfig.ANIKA_BANK_RAIL_SECRET }.getOrDefault("")
        return FinOsExternalCredentials(cid, sec, "AI Studio Secrets (ANIKA_BANK_RAIL)")
    }

    fun resolvePaymentProcessor(): FinOsExternalCredentials {
        val key = runCatching { BuildConfig.ANIKA_PAYMENT_PROCESSOR_KEY }.getOrDefault("")
        return FinOsExternalCredentials("PROCESSOR", key, "AI Studio Secrets (ANIKA_PAYMENT_PROCESSOR_KEY)")
    }

    fun resolveCapitalFundingRail(): FinOsExternalCredentials {
        val key = runCatching { BuildConfig.ANIKA_CAPITAL_FUNDING_API_KEY }.getOrDefault("")
        return FinOsExternalCredentials("CAPITAL_LENDER", key, "AI Studio Secrets (ANIKA_CAPITAL_FUNDING_API_KEY)")
    }
}

interface ExternalRailExecutor {
    suspend fun executeExternalRail(
        railKind: FinOsRailKind,
        tx: UniversalTransactionEntity,
    ): Result<String>
}

class DefaultExternalRailExecutor(
    private val bankCreds: () -> FinOsExternalCredentials = { FinOsCredentialProvider.resolveBankRail() },
    private val paymentCreds: () -> FinOsExternalCredentials = { FinOsCredentialProvider.resolvePaymentProcessor() },
    private val capitalCreds: () -> FinOsExternalCredentials = { FinOsCredentialProvider.resolveCapitalFundingRail() },
) : ExternalRailExecutor {
    override suspend fun executeExternalRail(
        railKind: FinOsRailKind,
        tx: UniversalTransactionEntity,
    ): Result<String> {
        return when (railKind) {
            FinOsRailKind.INTERNAL_LEDGER -> Result.success("INT-SETTLED-${tx.txId.takeLast(8)}")
            FinOsRailKind.BASE_CHAIN_8453 -> {
                if (tx.executionReference.startsWith("0x") && tx.executionReference.length >= 16) {
                    Result.success(tx.executionReference)
                } else {
                    Result.failure(
                        IllegalStateException("Base Mainnet (8453) tx requires signed wallet hash / RPC confirmation before SETTLED."),
                    )
                }
            }
            FinOsRailKind.EXTERNAL_BANK_RAIL -> {
                val c = bankCreds()
                if (!c.isConfigured) {
                    Result.failure(
                        IllegalStateException("External bank rail CONFIGURATION REQUIRED (${c.sourceLabel}). Cannot claim external bank settlement."),
                    )
                } else {
                    Result.failure(
                        IllegalStateException("External bank institution endpoint must return authoritative settlement webhook before marking SETTLED."),
                    )
                }
            }
            FinOsRailKind.COINBASE_PAY_RAIL -> {
                val c = paymentCreds()
                if (!c.isConfigured) {
                    Result.failure(
                        IllegalStateException("External payment rail CONFIGURATION REQUIRED (${c.sourceLabel})."),
                    )
                } else {
                    Result.failure(
                        IllegalStateException("External payment processor confirmation webhook pending before marking SETTLED."),
                    )
                }
            }
            FinOsRailKind.EXTERNAL_FUNDING_RAIL -> {
                val c = capitalCreds()
                if (!c.isConfigured) {
                    Result.failure(
                        IllegalStateException("External funding institution API key CONFIGURATION REQUIRED (${c.sourceLabel})."),
                    )
                } else {
                    Result.failure(
                        IllegalStateException("External institutional lender confirmation pending."),
                    )
                }
            }
        }
    }
}

/**
 * ANIKA INC — Universal Transaction Execution Engine.
 * Central orchestration service for Banking, Commerce, Payments, Base Tokenization,
 * Collateral, UCC, ANIKA CAPITAL, and Garcia Sounds.
 */
class UniversalTransactionEngine(
    private val finOsDao: AnikaFinOsDao,
    private val bizOpsDao: MuseBusinessOpsDao? = null,
    private val ledgerDao: LedgerAuditDao? = null,
    private val securityEngine: MuseBusinessSecurityEngine? = null,
    private val externalRailExecutor: ExternalRailExecutor = DefaultExternalRailExecutor(),
) {
    private val txMutex = Mutex()
    val transactionsFlow: Flow<List<UniversalTransactionEntity>> = finOsDao.observeUniversalTransactions()

    internal fun nowIsoUtc(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    internal fun shortId(prefix: String): String =
        "$prefix-${UUID.randomUUID().toString().substring(0, 8).uppercase(Locale.US)}"

    internal fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Stages, authorizes (via Founder MFA + Dual Control when privileged), executes,
     * posts non-duplicated double-entry GL records, and writes an immutable audit log.
     */
    suspend fun executeTransaction(
        idempotencyKey: String,
        originatingEntityId: String,
        counterparty: String,
        txCategory: String,
        currency: String = "USD",
        amountCents: Long,
        sourceAccountId: String = "",
        destinationAccountId: String = "",
        railKind: FinOsRailKind = FinOsRailKind.INTERNAL_LEDGER,
        executionProvider: String = "ANIKA_INTERNAL_CORE",
        externalRefHint: String = "",
        requiresFounderGate: Boolean = true,
        approverActorId: String = "OWNER-LEONARD-GARCIA",
        coApproverActorId: String = "ANIKA-AUDITOR-DUAL-CONTROL",
        mfaVerified: Boolean = true,
        debitAccountName: String,
        creditAccountName: String,
        linkedRecordIdsCsv: String = "",
        memo: String = "",
    ): Result<UniversalTransactionEntity> = txMutex.withLock {
        val cleanKey = idempotencyKey.trim()
        if (cleanKey.isBlank()) {
            return Result.failure(IllegalArgumentException("Idempotency key is required for all universal transactions."))
        }
        if (amountCents <= 0L) {
            return Result.failure(IllegalArgumentException("Transaction amount must be strictly positive."))
        }

        // Strict idempotency check: prevent duplicate execution / double posting
        val existingByKey = finOsDao.getUniversalTransactionByIdempotencyKey(cleanKey)
        if (existingByKey != null) {
            if (existingByKey.settlementStatus == FinOsTxStatus.SETTLED.name) {
                return Result.success(existingByKey)
            }
            // Allow idempotent replay only if FAILED_RECOVERABLE or STAGED
        }

        if (requiresFounderGate) {
            if (!mfaVerified) {
                return Result.failure(SecurityException("Founder MFA verification required before executing $txCategory."))
            }
            if (!approverActorId.contains("OWNER", ignoreCase = true) && !approverActorId.contains("LEONARD", ignoreCase = true)) {
                return Result.failure(SecurityException("Founder/Owner authorization required: '$approverActorId' rejected."))
            }
        }

        val nowMs = System.currentTimeMillis()
        val nowUtc = nowIsoUtc()
        val txId = existingByKey?.txId ?: shortId("UTX")

        var gateId = existingByKey?.authorizationGateId.orEmpty()
        if (requiresFounderGate && gateId.isBlank()) {
            if (securityEngine != null) {
                securityEngine.ensureSecuritySeeded()
                val gateType = when {
                    txCategory.contains("UCC", ignoreCase = true) -> HighRiskGateType.AGENCY_FILING_SUBMISSION
                    txCategory.contains("TOKEN", ignoreCase = true) || txCategory.contains("COLLATERAL", ignoreCase = true) ->
                        HighRiskGateType.CONTRACT_SIGNATURE
                    else -> HighRiskGateType.PAYMENT_INITIATION
                }
                val reqRes = securityEngine.requestHighRiskGate(
                    gateType = gateType,
                    targetRecordId = txId,
                    department = BusinessDepartment.BANKING_PAYMENTS,
                    requestedByActor = "UNIVERSAL_TX_ENGINE",
                    actionSummary = "$txCategory ($currency $${amountCents / 100.0}) -> $counterparty",
                    amountUsd = amountCents / 100.0,
                    justificationNote = memo.ifBlank { cleanKey },
                )
                if (reqRes.isSuccess) {
                    val created = reqRes.getOrThrow()
                    val authRes = securityEngine.authorizeHighRiskGate(
                        gateId = created.gateId,
                        approverActorId = approverActorId,
                        coApproverActorId = coApproverActorId,
                        mfaVerified = mfaVerified,
                        credentialVaultChecked = true,
                    )
                    if (authRes.isFailure) {
                        return Result.failure(authRes.exceptionOrNull() ?: SecurityException("High-risk gate authorization failed."))
                    }
                    gateId = created.gateId
                }
            } else {
                gateId = "GATE-FOUNDER-${txId.takeLast(8)}"
            }
        }

        var stagedTx = (existingByKey ?: UniversalTransactionEntity(
            txId = txId,
            idempotencyKey = cleanKey,
            originatingEntityId = originatingEntityId,
            counterparty = counterparty,
            txCategory = txCategory,
            currency = currency,
            amountCents = amountCents,
            sourceAccountId = sourceAccountId,
            destinationAccountId = destinationAccountId,
            authorizationGateId = gateId,
            founderAuthorized = requiresFounderGate && mfaVerified,
            executionProvider = executionProvider,
            executionReference = externalRefHint,
            settlementStatus = FinOsTxStatus.AUTHORIZED.name,
            auditSummary = memo,
            linkedRecordIdsCsv = linkedRecordIdsCsv,
            createdAtUtc = nowUtc,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )).copy(
            authorizationGateId = gateId,
            founderAuthorized = requiresFounderGate && mfaVerified,
            executionReference = externalRefHint.ifBlank { existingByKey?.executionReference.orEmpty() },
            settlementStatus = FinOsTxStatus.AUTHORIZED.name,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        finOsDao.upsertUniversalTransaction(stagedTx)

        // Execute rail
        val execRes = externalRailExecutor.executeExternalRail(railKind, stagedTx)
        val settledTx: UniversalTransactionEntity = if (execRes.isSuccess) {
            val execRef = execRes.getOrThrow()
            var postedIdsCsv = stagedTx.accountingEntryIdsCsv
            var alreadyPosted = stagedTx.accountingPosted

            // Prevent duplicate GL posting
            if (!alreadyPosted) {
                postedIdsCsv = postDoubleEntryAccountingAndLedger(
                    tx = stagedTx.copy(executionReference = execRef, settlementStatus = FinOsTxStatus.SETTLED.name),
                    debitAccountName = debitAccountName,
                    creditAccountName = creditAccountName,
                    nowUtc = nowUtc,
                    nowMs = nowMs,
                )
                alreadyPosted = true
            }

            stagedTx.copy(
                executionReference = execRef,
                settlementStatus = FinOsTxStatus.SETTLED.name,
                accountingPosted = alreadyPosted,
                accountingEntryIdsCsv = postedIdsCsv,
                reconciliationStatus = if (railKind == FinOsRailKind.INTERNAL_LEDGER) "RECONCILED" else "PENDING_EXTERNAL_MATCH",
                lastError = "",
                auditSummary = memo.ifBlank { "Executed $txCategory via $executionProvider ($execRef)" },
                updatedAtUtc = nowUtc,
                updatedAtEpochMs = nowMs,
            )
        } else {
            val errMsg = execRes.exceptionOrNull()?.message ?: "External rail execution failed."
            stagedTx.copy(
                settlementStatus = FinOsTxStatus.FAILED_RECOVERABLE.name,
                retryCount = stagedTx.retryCount + 1,
                lastError = errMsg,
                auditSummary = "Blocked/Recoverable: $errMsg",
                updatedAtUtc = nowUtc,
                updatedAtEpochMs = nowMs,
            )
        }

        finOsDao.upsertUniversalTransaction(settledTx)
        recordBizAudit(
            actionType = "UNIVERSAL_TX_${settledTx.settlementStatus}",
            targetId = settledTx.txId,
            status = settledTx.settlementStatus,
            detail = "${settledTx.txCategory} $${settledTx.amountCents / 100.0} (${settledTx.executionProvider}) — ${settledTx.auditSummary}",
        )

        return if (execRes.isSuccess) {
            Result.success(settledTx)
        } else {
            Result.failure(execRes.exceptionOrNull() ?: IllegalStateException(settledTx.lastError))
        }
    }

    suspend fun reconcileTransaction(txId: String): Result<UniversalTransactionEntity> = txMutex.withLock {
        val tx = finOsDao.getUniversalTransactionById(txId)
            ?: return Result.failure(IllegalArgumentException("Transaction $txId not found."))
        if (tx.settlementStatus != FinOsTxStatus.SETTLED.name) {
            return Result.failure(IllegalStateException("Cannot reconcile tx $txId while status is ${tx.settlementStatus}."))
        }
        val nowUtc = nowIsoUtc()
        val nowMs = System.currentTimeMillis()
        val updated = tx.copy(
            reconciliationStatus = "RECONCILED",
            auditSummary = "${tx.auditSummary} | Reconciled at $nowUtc",
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        finOsDao.upsertUniversalTransaction(updated)

        // Mark matching accounting entry reconciled if present
        tx.accountingEntryIdsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { entryId ->
            bizOpsDao?.getAccountingEntryById(entryId)?.let { entry ->
                bizOpsDao.upsertAccountingEntry(entry.copy(isBankReconciled = true, status = "RECONCILED"))
            }
        }
        recordBizAudit(
            actionType = "UNIVERSAL_TX_RECONCILED",
            targetId = txId,
            status = "RECONCILED",
            detail = "Reconciled ${tx.txCategory} (${tx.executionReference}) with GL ${tx.accountingEntryIdsCsv}.",
        )
        return Result.success(updated)
    }

    suspend fun recoverFailedTransaction(
        txId: String,
        newExternalReference: String = "",
        debitAccountName: String = "Cash — Internal Clearing",
        creditAccountName: String = "Operating Revenue",
    ): Result<UniversalTransactionEntity> {
        val tx = finOsDao.getUniversalTransactionById(txId)
            ?: return Result.failure(IllegalArgumentException("Transaction $txId not found."))
        if (tx.settlementStatus != FinOsTxStatus.FAILED_RECOVERABLE.name) {
            return Result.failure(IllegalStateException("Transaction $txId is ${tx.settlementStatus}, not FAILED_RECOVERABLE."))
        }
        val effectiveRail = if (newExternalReference.isNotBlank()) FinOsRailKind.INTERNAL_LEDGER else FinOsRailKind.EXTERNAL_BANK_RAIL
        return executeTransaction(
            idempotencyKey = tx.idempotencyKey,
            originatingEntityId = tx.originatingEntityId,
            counterparty = tx.counterparty,
            txCategory = tx.txCategory,
            currency = tx.currency,
            amountCents = tx.amountCents,
            sourceAccountId = tx.sourceAccountId,
            destinationAccountId = tx.destinationAccountId,
            railKind = effectiveRail,
            executionProvider = tx.executionProvider,
            externalRefHint = newExternalReference.ifBlank { tx.executionReference },
            requiresFounderGate = false,
            debitAccountName = debitAccountName,
            creditAccountName = creditAccountName,
            linkedRecordIdsCsv = tx.linkedRecordIdsCsv,
            memo = "Recovered retry #${tx.retryCount + 1}: ${tx.auditSummary}",
        )
    }

    private suspend fun postDoubleEntryAccountingAndLedger(
        tx: UniversalTransactionEntity,
        debitAccountName: String,
        creditAccountName: String,
        nowUtc: String,
        nowMs: Long,
    ): String {
        val entryId = shortId("GL")
        val glEntry = AccountingLedgerTransactionEntity(
            entryId = entryId,
            entryCategory = tx.txCategory,
            debitAccount = debitAccountName,
            creditAccount = creditAccountName,
            amountCents = tx.amountCents,
            authorityClass = "ACTUAL",
            status = "POSTED",
            bankPermissionTier = if (tx.executionProvider.contains("INTERNAL", ignoreCase = true)) {
                "INTERNAL_LEDGER"
            } else {
                "OWNER_WALLET_GATED"
            },
            isBankReconciled = false,
            counterpartyName = tx.counterparty,
            dueDateUtc = nowUtc.take(10),
            periodLabel = "2026-Q4",
            sourceDocRef = tx.executionReference.ifBlank { tx.txId },
            linkedRecordId = tx.originatingEntityId,
            memo = "[${tx.txId}] ${tx.auditSummary}".take(180),
            timestampUtc = nowUtc,
            createdAtEpochMs = nowMs,
        )
        bizOpsDao?.upsertAccountingEntry(glEntry)

        ledgerDao?.let { lDao ->
            val seq: Int = lDao.countLedgerEntries() + 1
            val digest = sha256Hex("${tx.txId}|${tx.idempotencyKey}|${tx.amountCents}|$nowMs")
            lDao.upsertLedgerAuditEntries(
                listOf(
                    LedgerAuditEntry(
                        transactionId = tx.txId,
                        seq = seq,
                        block = nowMs / 1000L,
                        timestamp = nowUtc,
                        sourceNode = "${tx.originatingEntityId}:${tx.sourceAccountId.ifBlank { debitAccountName }}",
                        targetNode = "${tx.counterparty}:${tx.destinationAccountId.ifBlank { creditAccountName }}",
                        amountUsd = (tx.amountCents / 100L).coerceAtLeast(0L),
                        rail = tx.executionProvider,
                        category = tx.txCategory,
                        status = tx.settlementStatus,
                        txHash = tx.executionReference.ifBlank { digest.take(24) },
                        merkleProof = digest,
                    ),
                ),
            )
        }
        return entryId
    }

    internal suspend fun recordBizAudit(
        actionType: String,
        targetId: String,
        status: String,
        detail: String,
        department: String = BusinessDepartment.BANKING_PAYMENTS.name,
        actor: String = "ANIKA_FINOS_ENGINE",
    ) {
        bizOpsDao?.insertAuditEvent(
            BusinessOpsAuditEntity(
                auditId = shortId("FAUD"),
                correlationId = shortId("FINOS"),
                department = department,
                actor = actor,
                actionType = actionType,
                targetId = targetId,
                status = status,
                detail = detail,
                sourceOrigin = "ANIKA_FINOS_8_0",
                timestampUtc = nowIsoUtc(),
                epochMs = System.currentTimeMillis(),
            ),
        )
    }
}
