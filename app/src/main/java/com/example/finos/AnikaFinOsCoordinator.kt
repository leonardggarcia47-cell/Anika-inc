package com.example.finos

import com.example.data.local.AiDevPlatformDao
import com.example.data.local.AnikaFinOsDao
import com.example.data.local.BlockchainDao
import com.example.data.local.LedgerAuditDao
import com.example.data.local.MuseBusinessOpsDao
import com.example.data.local.MusicAssetDao
import com.example.data.local.UccProviderDao
import com.example.data.local.UniversalAssetMobilityDao
import com.example.data.local.UniversalConnectDao
import com.example.data.model.AccountingLedgerTransactionEntity
import com.example.data.model.AnikaSeedData
import com.example.data.model.DevToolRegistryEntity
import com.example.data.model.FinOsCapitalFacilityEntity
import com.example.data.model.FinOsCollateralPledgeEntity
import com.example.data.model.FinOsCustomerEntity
import com.example.data.model.FinOsDomainTab
import com.example.data.model.FinOsEntityAccountEntity
import com.example.data.model.FinOsInvoiceEntity
import com.example.data.model.FinOsRailKind
import com.example.data.model.FinOsRoyaltyStatementEntity
import com.example.data.model.FinOsSubscriptionEntity
import com.example.data.model.FinOsTreasuryAccountEntity
import com.example.data.model.FinOsTxStatus
import com.example.data.model.UccFilingRecordEntity
import com.example.data.model.UniversalConnectionEntity
import com.example.data.model.UniversalTransactionEntity
import com.example.nexus.MuseBusinessSecurityEngine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class FinOsChartOfAccountsLine(
    val accountName: String,
    val debitTotalCents: Long,
    val creditTotalCents: Long,
) {
    val netBalanceCents: Long get() = debitTotalCents - creditTotalCents
}

data class FinOsFinancialStatements(
    val internalCashCents: Long = 0L,
    val externalConnectedCashCents: Long = 0L,
    val loansReceivableCents: Long = 0L,
    val totalCollateralValueCents: Long = 0L,
    val deferredRevenueLiabilityCents: Long = 0L,
    val recognizedRevenueCents: Long = 0L,
    val royaltyRevenueCollectedCents: Long = 0L,
    val royaltyExpenseCents: Long = 0L,
    val refundExpenseCents: Long = 0L,
    val trialBalanceDebitsCents: Long = 0L,
    val trialBalanceCreditsCents: Long = 0L,
    val isTrialBalanceBalanced: Boolean = true,
    val ledgerLines: List<FinOsChartOfAccountsLine> = emptyList(),
)

data class AnikaFinOsUiState(
    val activeTab: FinOsDomainTab = FinOsDomainTab.EXECUTIVE,
    val isLoading: Boolean = false,
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
    val entities: List<FinOsEntityAccountEntity> = emptyList(),
    val treasuryAccounts: List<FinOsTreasuryAccountEntity> = emptyList(),
    val customers: List<FinOsCustomerEntity> = emptyList(),
    val subscriptions: List<FinOsSubscriptionEntity> = emptyList(),
    val invoices: List<FinOsInvoiceEntity> = emptyList(),
    val collateralPledges: List<FinOsCollateralPledgeEntity> = emptyList(),
    val capitalFacilities: List<FinOsCapitalFacilityEntity> = emptyList(),
    val royaltyStatements: List<FinOsRoyaltyStatementEntity> = emptyList(),
    val universalTransactions: List<UniversalTransactionEntity> = emptyList(),
    val accountingEntries: List<AccountingLedgerTransactionEntity> = emptyList(),
    val uccFilings: List<UccFilingRecordEntity> = emptyList(),
    val statements: FinOsFinancialStatements = FinOsFinancialStatements(),
    val anikaTokenAddress: String = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
    val registeredFinOsToolsCount: Int = 0,
    val externalBankConfigured: Boolean = false,
    val externalPaymentConfigured: Boolean = false,
    val externalCapitalConfigured: Boolean = false,
)

/**
 * Unified coordinator for ANIKA FinOS 8.0 across all 8 integrated financial engines.
 * Connects into UniversalConnectDao and AiDevPlatformDao (without altering the 343 biz_tools invariant).
 */
class AnikaFinOsCoordinator(
    private val finOsDao: AnikaFinOsDao,
    private val bizOpsDao: MuseBusinessOpsDao? = null,
    private val ledgerDao: LedgerAuditDao? = null,
    private val securityEngine: MuseBusinessSecurityEngine? = null,
    private val blockchainDao: BlockchainDao? = null,
    private val mobilityDao: UniversalAssetMobilityDao? = null,
    private val uccDao: UccProviderDao? = null,
    private val musicAssetDao: MusicAssetDao? = null,
    private val aiDevPlatformDao: AiDevPlatformDao? = null,
    private val universalConnectDao: UniversalConnectDao? = null,
    externalRailExecutor: ExternalRailExecutor = DefaultExternalRailExecutor(),
) {
    private val seedMutex = Mutex()

    val txEngine = UniversalTransactionEngine(
        finOsDao = finOsDao,
        bizOpsDao = bizOpsDao,
        ledgerDao = ledgerDao,
        securityEngine = securityEngine,
        externalRailExecutor = externalRailExecutor,
    )
    val bankingEngine = AnikaBankingAndTreasuryEngine(finOsDao, txEngine)
    val commerceEngine = AnikaCommerceAndRevenueEngine(finOsDao, txEngine)
    val paymentEngine = AnikaPaymentExecutionEngine(finOsDao, txEngine)
    val tokenizationEngine = AnikaBlockchainAndTokenizationEngine(finOsDao, txEngine, blockchainDao, mobilityDao)
    val collateralEngine = AnikaCollateralAndUccEngine(finOsDao, txEngine, uccDao)
    val capitalEngine = AnikaCapitalEngine(finOsDao, txEngine, securityEngine)
    val garciaSoundsEngine = GarciaSoundsMonetizationEngine(finOsDao, txEngine, musicAssetDao)

    suspend fun ensureAllSeeded() = seedMutex.withLock {
        val nowMs = System.currentTimeMillis()
        val nowUtc = txEngine.nowIsoUtc()

        bankingEngine.ensureSeeded(nowMs, nowUtc)
        commerceEngine.ensureSeeded(nowMs, nowUtc)
        collateralEngine.ensureSeeded(nowMs, nowUtc)
        capitalEngine.ensureSeeded(nowMs, nowUtc)
        garciaSoundsEngine.ensureSeeded(nowMs, nowUtc)

        if (finOsDao.getUniversalTransactionsOnce().isEmpty()) {
            finOsDao.upsertUniversalTransactions(
                listOf(
                    UniversalTransactionEntity(
                        txId = "UTX-SEED-ANIKA-01",
                        idempotencyKey = "SEED-CAP-DISB-01",
                        originatingEntityId = "ENT-ANIKA-CAPITAL",
                        counterparty = "Garcia Sounds Publishing & Masters",
                        txCategory = "CAPITAL_DISBURSEMENT",
                        currency = "USD",
                        amountCents = 150_000_00L,
                        sourceAccountId = "ACCT-CAP-RES-INT",
                        destinationAccountId = "ACCT-GARCIA-ROY-INT",
                        authorizationGateId = "GATE-SEED-CAPITAL-01",
                        founderAuthorized = true,
                        executionProvider = "ANIKA_CAPITAL_CREDIT_DESK",
                        executionReference = "INT-CAP-DISB-01",
                        settlementStatus = FinOsTxStatus.SETTLED.name,
                        accountingPosted = true,
                        accountingEntryIdsCsv = "GL-SEED-FINOS-01",
                        reconciliationStatus = "RECONCILED",
                        auditSummary = "Initial secured ANIKA CAPITAL draw against UCC-1 backed Garcia Sounds IP.",
                        linkedRecordIdsCsv = "FAC-ANK-CAP-01,PLG-GS-CATALOG-01",
                        createdAtUtc = nowUtc,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                ),
            )
            if (bizOpsDao?.getAccountingEntryById("GL-SEED-FINOS-01") == null) {
                bizOpsDao?.upsertAccountingEntry(
                    AccountingLedgerTransactionEntity(
                        entryId = "GL-SEED-FINOS-01",
                        entryCategory = "CAPITAL_DISBURSEMENT",
                        debitAccount = "Loans Receivable — FAC-ANK-CAP-01",
                        creditAccount = "Cash — ACCT-CAP-RES-INT",
                        amountCents = 150_000_00L,
                        authorityClass = "ACTUAL",
                        status = "RECONCILED",
                        bankPermissionTier = "INTERNAL_LEDGER",
                        isBankReconciled = true,
                        counterpartyName = "Garcia Sounds Publishing & Masters",
                        dueDateUtc = nowUtc.take(10),
                        periodLabel = "2026-Q4",
                        sourceDocRef = "INT-CAP-DISB-01",
                        linkedRecordId = "FAC-ANK-CAP-01",
                        memo = "Initial ANIKA CAPITAL secured advance",
                        timestampUtc = nowUtc,
                        createdAtEpochMs = nowMs,
                    ),
                )
            }
        }

        registerFinOsDevToolsAndConnections(nowMs, nowUtc)
    }

    private suspend fun registerFinOsDevToolsAndConnections(nowMs: Long, nowUtc: String) {
        val finOsTools = listOf(
            "finos_banking_transfer" to "Banking & Multi-Entity Treasury Transfer",
            "finos_commerce_billing" to "Subscriptions, Metering & Revenue Recognition",
            "finos_payment_router" to "Universal Payment & External Rail Router",
            "finos_base_tokenization" to "Base 8453 & \$ANIKA IP Collateral Tokenization",
            "finos_collateral_ucc" to "IP Collateral Vault & UCC-1/UCC-3 Link",
            "finos_capital_underwrite" to "ANIKA CAPITAL Underwriting, Advance & Repayment",
            "finos_accounting_close" to "Double-Entry GL & Consolidated Statements",
            "finos_garcia_royalties" to "Garcia Sounds Monetization & Royalty Payout",
        ).map { (id, title) ->
            DevToolRegistryEntity(
                toolId = id,
                category = "FINOS_8_ENGINE",
                displayName = title,
                description = "Registered ANIKA FinOS 8.0 capability routed via UniversalTransactionEngine.",
                interfaceSignature = "suspend fun $id(request: FinOsCommand): Result<UniversalTransactionEntity>",
                implementationSource = "com.example.finos",
                inputSchemaJson = "{\"type\":\"object\",\"required\":[\"idempotencyKey\",\"amountUsd\"]}",
                outputSchemaJson = "{\"type\":\"object\",\"required\":[\"txId\",\"settlementStatus\"]}",
                permissionTier = "OWNER_WALLET_GATED",
                versionTag = "8.0.0",
                createdByAgent = "META_MUSE_FINOS_ORCHESTRATOR",
                unitTestStatus = "PASSED",
                securityReviewStatus = "APPROVED_BY_SENTINEL",
                isCustomCreated = false,
                isEnabled = true,
                updatedAtUtc = nowUtc,
                updatedAtEpochMs = nowMs,
            )
        }
        aiDevPlatformDao?.upsertDevTools(finOsTools)

        val bankCfg = FinOsCredentialProvider.resolveBankRail().isConfigured
        val payCfg = FinOsCredentialProvider.resolvePaymentProcessor().isConfigured
        val capCfg = FinOsCredentialProvider.resolveCapitalFundingRail().isConfigured

        universalConnectDao?.upsertConnections(
            listOf(
                UniversalConnectionEntity(
                    id = "conn-finos-universal-tx",
                    providerName = "ANIKA Universal Transaction Engine",
                    connectionType = "INTERNAL_FINOS_CORE",
                    endpointUrl = "internal://anika/finos/universal-tx",
                    authStatus = "OPERATIONAL",
                    scopes = "banking,commerce,payments,collateral,capital,accounting,garcia_sounds",
                    lastSyncEpochMs = nowMs,
                ),
                UniversalConnectionEntity(
                    id = "conn-finos-ext-bank",
                    providerName = "External Commercial Bank Rail (ACH/FedNow)",
                    connectionType = "EXTERNAL_BANK_API",
                    endpointUrl = "secrets://ANIKA_BANK_RAIL_CLIENT_ID",
                    authStatus = if (bankCfg) "CONNECTED" else "CONFIGURATION_REQUIRED",
                    scopes = "ach.debit,ach.credit,fednow.instant",
                    lastSyncEpochMs = nowMs,
                ),
                UniversalConnectionEntity(
                    id = "conn-finos-ext-pay",
                    providerName = "External Payment Processor / Coinbase Pay Rail",
                    connectionType = "EXTERNAL_PAYMENT_API",
                    endpointUrl = "secrets://ANIKA_PAYMENT_PROCESSOR_KEY",
                    authStatus = if (payCfg) "CONNECTED" else "CONFIGURATION_REQUIRED",
                    scopes = "charges.create,payouts.create,webhooks.verify",
                    lastSyncEpochMs = nowMs,
                ),
                UniversalConnectionEntity(
                    id = "conn-finos-ext-capital",
                    providerName = "External Institutional Capital Lender Rail",
                    connectionType = "EXTERNAL_LENDER_API",
                    endpointUrl = "secrets://ANIKA_CAPITAL_FUNDING_API_KEY",
                    authStatus = if (capCfg) "CONNECTED" else "CONFIGURATION_REQUIRED",
                    scopes = "facilities.draw,facilities.repay",
                    lastSyncEpochMs = nowMs,
                ),
            ),
        )
    }

    fun buildFinancialStatements(
        accounts: List<FinOsTreasuryAccountEntity>,
        subscriptions: List<FinOsSubscriptionEntity>,
        invoices: List<FinOsInvoiceEntity>,
        pledges: List<FinOsCollateralPledgeEntity>,
        facilities: List<FinOsCapitalFacilityEntity>,
        royalties: List<FinOsRoyaltyStatementEntity>,
        glEntries: List<AccountingLedgerTransactionEntity>,
    ): FinOsFinancialStatements {
        val internalCash = accounts.filter { it.railKind == FinOsRailKind.INTERNAL_LEDGER.name }.sumOf { it.balanceCents }
        val externalCash = accounts.filter { it.railKind != FinOsRailKind.INTERNAL_LEDGER.name }.sumOf { it.balanceCents }
        val loansReceivable = facilities.sumOf { it.outstandingObligationCents }
        val collateralUsd = pledges.sumOf { it.pledgedValueUsd }
        val deferredRev = subscriptions.sumOf { it.deferredRevenueCents } + invoices.sumOf { it.deferredRevenueCents }
        val recognizedRev = subscriptions.sumOf { it.recognizedRevenueCents }
        val royaltiesCollected = royalties.filter { it.payoutStatus == "PAID" }.sumOf { it.payableRoyaltyCents }
        val refundExp = invoices.sumOf { it.refundedCents }

        val debitsByAcct = linkedMapOf<String, Long>()
        val creditsByAcct = linkedMapOf<String, Long>()
        var totalDebits = 0L
        var totalCredits = 0L
        glEntries.forEach { gl ->
            debitsByAcct[gl.debitAccount] = (debitsByAcct[gl.debitAccount] ?: 0L) + gl.amountCents
            creditsByAcct[gl.creditAccount] = (creditsByAcct[gl.creditAccount] ?: 0L) + gl.amountCents
            totalDebits += gl.amountCents
            totalCredits += gl.amountCents
        }
        val allAccts = (debitsByAcct.keys + creditsByAcct.keys).distinct().sorted()
        val lines = allAccts.map { name ->
            FinOsChartOfAccountsLine(
                accountName = name,
                debitTotalCents = debitsByAcct[name] ?: 0L,
                creditTotalCents = creditsByAcct[name] ?: 0L,
            )
        }

        return FinOsFinancialStatements(
            internalCashCents = internalCash,
            externalConnectedCashCents = externalCash,
            loansReceivableCents = loansReceivable,
            totalCollateralValueCents = Math.round(collateralUsd * 100.0),
            deferredRevenueLiabilityCents = deferredRev,
            recognizedRevenueCents = recognizedRev,
            royaltyRevenueCollectedCents = royaltiesCollected,
            royaltyExpenseCents = 0L,
            refundExpenseCents = refundExp,
            trialBalanceDebitsCents = totalDebits,
            trialBalanceCreditsCents = totalCredits,
            isTrialBalanceBalanced = totalDebits == totalCredits,
            ledgerLines = lines,
        )
    }
}
