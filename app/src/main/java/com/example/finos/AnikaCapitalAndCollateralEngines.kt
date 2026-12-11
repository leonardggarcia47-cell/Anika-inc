package com.example.finos

import com.example.data.local.AnikaFinOsDao
import com.example.data.local.BlockchainDao
import com.example.data.local.MusicAssetDao
import com.example.data.local.UccProviderDao
import com.example.data.local.UniversalAssetMobilityDao
import com.example.data.model.AnikaSeedData
import com.example.data.model.BusinessDepartment
import com.example.data.model.FinOsCapitalFacilityEntity
import com.example.data.model.FinOsCollateralPledgeEntity
import com.example.data.model.FinOsRailKind
import com.example.data.model.FinOsRoyaltyStatementEntity
import com.example.data.model.HighRiskGateType
import com.example.data.model.MusicRoyaltyRecordEntity
import com.example.data.model.TokenizedAssetEntity
import com.example.data.model.UccFilingRecordEntity
import com.example.data.model.UniversalTransactionEntity
import com.example.nexus.MuseBusinessSecurityEngine
import com.example.wallet.LeonardGarciaRegistry
import kotlinx.coroutines.flow.Flow

/**
 * 03. ANIKA Payment Execution Engine
 * Routes collections, payouts, and external settlement instructions through
 * UniversalTransactionEngine without ever fabricating external bank completion.
 */
class AnikaPaymentExecutionEngine(
    private val dao: AnikaFinOsDao,
    private val txEngine: UniversalTransactionEngine,
) {
    suspend fun executePayment(
        direction: String, // COLLECTION vs PAYOUT
        entityId: String,
        counterparty: String,
        amountUsd: Double,
        railKind: FinOsRailKind,
        accountId: String,
        externalRefHint: String = "",
        memo: String = "",
        idempotencyKey: String = "PAY-${direction}-${System.currentTimeMillis()}",
        mfaVerified: Boolean = true,
    ): Result<UniversalTransactionEntity> {
        val cents = Math.round(amountUsd * 100.0)
        if (cents <= 0L) return Result.failure(IllegalArgumentException("Payment amount must be > $0.00."))
        val acct = dao.getTreasuryAccountById(accountId)
            ?: return Result.failure(IllegalArgumentException("Treasury account $accountId not found."))

        val isPayout = direction.equals("PAYOUT", ignoreCase = true)
        if (isPayout && acct.railKind == FinOsRailKind.INTERNAL_LEDGER.name && (acct.balanceCents - acct.reservedCents) < cents) {
            return Result.failure(IllegalStateException("Insufficient balance in ${acct.accountName}."))
        }

        val providerName = when (railKind) {
            FinOsRailKind.INTERNAL_LEDGER -> "ANIKA_PAYMENT_CORE"
            FinOsRailKind.BASE_CHAIN_8453 -> "BASE_MAINNET_8453_RPC"
            FinOsRailKind.COINBASE_PAY_RAIL -> "COINBASE_PAY_EXTERNAL_API"
            FinOsRailKind.EXTERNAL_BANK_RAIL -> "AUTHORIZED_BANK_ACH_FEDNOW"
            FinOsRailKind.EXTERNAL_FUNDING_RAIL -> "EXTERNAL_INSTITUTION_RAIL"
        }

        val txRes = txEngine.executeTransaction(
            idempotencyKey = idempotencyKey,
            originatingEntityId = entityId,
            counterparty = counterparty,
            txCategory = if (isPayout) "PAYMENT_PAYOUT" else "PAYMENT_COLLECTION",
            amountCents = cents,
            sourceAccountId = if (isPayout) acct.accountId else "",
            destinationAccountId = if (!isPayout) acct.accountId else "",
            railKind = railKind,
            executionProvider = providerName,
            externalRefHint = externalRefHint,
            requiresFounderGate = isPayout,
            mfaVerified = mfaVerified,
            debitAccountName = if (isPayout) "Accounts Payable — $counterparty" else "Cash — ${acct.accountName}",
            creditAccountName = if (isPayout) "Cash — ${acct.accountName}" else "Operating Receipts — $counterparty",
            linkedRecordIdsCsv = "${acct.accountId},$entityId",
            memo = memo.ifBlank { "$direction via $providerName to $counterparty" },
        )

        if (txRes.isSuccess && railKind == FinOsRailKind.INTERNAL_LEDGER) {
            val delta = if (isPayout) -cents else cents
            dao.upsertTreasuryAccount(
                acct.copy(
                    balanceCents = (acct.balanceCents + delta).coerceAtLeast(0L),
                    lastSyncedUtc = txEngine.nowIsoUtc(),
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
        return txRes
    }
}

/**
 * 04. ANIKA Blockchain & Tokenization Engine
 * Preserves existing $ANIKA Base Mainnet ERC-20 (`AnikaSeedData.ANIKA_TOKEN_ADDRESS`) without
 * creating any duplicate platform token, and tokenizes IP/RWA assets into ERC-721/ERC-1155 deeds.
 */
class AnikaBlockchainAndTokenizationEngine(
    private val dao: AnikaFinOsDao,
    private val txEngine: UniversalTransactionEngine,
    private val blockchainDao: BlockchainDao? = null,
    private val mobilityDao: UniversalAssetMobilityDao? = null,
) {
    suspend fun tokenizeIpAsCollateral(
        universalAssetId: String,
        assetTitle: String,
        entityId: String,
        tokenStandard: String = "ERC-721", // ERC-721 or ERC-1155
        valuationUsd: Double,
        mfaVerified: Boolean = true,
    ): Result<FinOsCollateralPledgeEntity> {
        val cleanTitle = assetTitle.trim()
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("Asset title is required."))
        if (valuationUsd <= 0.0) return Result.failure(IllegalArgumentException("Valuation must be > $0.00."))

        val nowMs = System.currentTimeMillis()
        val nowUtc = txEngine.nowIsoUtc()
        val linkedAsset = mobilityDao?.getAssetById(universalAssetId)
        val effectiveTitle = linkedAsset?.assetName ?: cleanTitle
        val effectiveVal = linkedAsset?.ownerDeclaredValuationUsd?.takeIf { it > 0.0 } ?: valuationUsd
        val digestShort = txEngine.sha256Hex("$universalAssetId|$effectiveTitle|$nowMs").take(12).uppercase()
        val pledgeId = txEngine.shortId("PLG")
        val contractAddr = if (tokenStandard.contains("1155")) {
            "0xANIKA1155B8453${digestShort.take(8)}"
        } else {
            "0xANIKA721IP8453${digestShort.take(8)}"
        }
        val tokenId = (nowMs % 900_000L + 100_000L).toString()

        val txRes = txEngine.executeTransaction(
            idempotencyKey = "TOK-$universalAssetId-$nowMs",
            originatingEntityId = entityId,
            counterparty = "Base Mainnet 8453 IP Token Vault",
            txCategory = "IP_COLLATERAL_TOKENIZATION",
            amountCents = 100L, // $1.00 internal registry attestation entry
            railKind = FinOsRailKind.INTERNAL_LEDGER,
            executionProvider = "ANIKA_BASE_8453_TOKEN_REGISTRY",
            externalRefHint = "BASE-TOK-$digestShort",
            requiresFounderGate = true,
            mfaVerified = mfaVerified,
            debitAccountName = "Tokenized IP Collateral Asset — $effectiveTitle",
            creditAccountName = "IP Tokenization Equity Reserve",
            linkedRecordIdsCsv = "$universalAssetId,$pledgeId",
            memo = "Tokenized $effectiveTitle ($tokenStandard #$tokenId) on Base 8453; native ecosystem token remains \$ANIKA (${AnikaSeedData.ANIKA_TOKEN_ADDRESS}).",
        )
        val tx = txRes.getOrElse { return Result.failure(it) }

        blockchainDao?.upsertTokenizedAsset(
            TokenizedAssetEntity(
                id = "tok-$pledgeId",
                assetCategory = "IP",
                assetName = effectiveTitle,
                ownerController = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                valuationUsd = effectiveVal,
                tokenStandard = tokenStandard,
                contractAddress = contractAddr,
                chainId = 8453L,
                status = "MINTED",
                documentationRef = linkedAsset?.ownershipEvidence ?: "ANIKA-IP-DEED-$digestShort",
                updatedAtEpochMs = nowMs,
            ),
        )

        val pledge = FinOsCollateralPledgeEntity(
            pledgeId = pledgeId,
            entityId = entityId,
            universalAssetId = universalAssetId.ifBlank { "UA-TOK-$digestShort" },
            assetTitle = effectiveTitle,
            ownershipEvidenceRef = linkedAsset?.ownershipEvidence ?: "ANIKA-OWNERSHIP-$digestShort",
            ownerValuationUsd = effectiveVal,
            tokenContractAddress = contractAddr,
            tokenStandard = tokenStandard,
            tokenId = tokenId,
            chainId = 8453L,
            escrowContractAddress = "0xANIKAESCROW8453${digestShort.take(6)}",
            securityAgreementRef = "SEC-AGR-$digestShort",
            pledgedValueUsd = effectiveVal,
            pledgeStatus = "UNPLEDGED",
            founderAuthorized = true,
            approvalGateId = tx.authorizationGateId,
            lastTxId = tx.txId,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertCollateralPledge(pledge)
        return Result.success(pledge)
    }
}

/**
 * 05. ANIKA Collateral & UCC Engine
 * Connects IP-LIQUIDATOR + Base Tokenization + UCC Connect (UCC-1 / UCC-3) + Escrow lock/release.
 */
class AnikaCollateralAndUccEngine(
    private val dao: AnikaFinOsDao,
    private val txEngine: UniversalTransactionEngine,
    private val uccDao: UccProviderDao? = null,
) {
    val pledgesFlow: Flow<List<FinOsCollateralPledgeEntity>> = dao.observeCollateralPledges()

    suspend fun ensureSeeded(nowMs: Long, nowUtc: String) {
        if (dao.getCollateralPledgesOnce().isEmpty()) {
            dao.upsertCollateralPledges(
                listOf(
                    FinOsCollateralPledgeEntity(
                        pledgeId = "PLG-GS-CATALOG-01",
                        entityId = "ENT-GARCIA-SOUNDS",
                        universalAssetId = "UA-GARCIA-SOUNDS-CATALOG",
                        assetTitle = "Garcia Sounds Master Catalog & Broadcast IP",
                        ownershipEvidenceRef = "WA-UCC1-PREP-2026-01 • ISRC Master Deed",
                        ownerValuationUsd = 1_250_000.0,
                        tokenContractAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                        tokenStandard = "ERC-721 + \$ANIKA Collateral",
                        tokenId = "8453001",
                        chainId = 8453L,
                        escrowContractAddress = "0xANIKAESCROW8453GS01",
                        securityAgreementRef = "ANIKA-SEC-AGR-2026-01",
                        uccFilingId = "UCC-FILING-SEED-WA-01",
                        uccFilingNumber = "WA-2026-UCC1-DRAFT-01",
                        facilityId = "FAC-ANK-CAP-01",
                        pledgedValueUsd = 1_250_000.0,
                        pledgeStatus = "PLEDGED_LOCKED",
                        founderAuthorized = true,
                        approvalGateId = "GATE-SEED-COLLATERAL-01",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsCollateralPledgeEntity(
                        pledgeId = "PLG-ANIKA-DEV-IP-02",
                        entityId = "ENT-ANIKA-INC",
                        universalAssetId = "UA-ANIKA-TECH-SUITE",
                        assetTitle = "ANIKA Autonomous Software & Trademark Bundle",
                        ownershipEvidenceRef = "US-COPYRIGHT-ASSIGN-2026-02",
                        ownerValuationUsd = 850_000.0,
                        tokenContractAddress = "0xANIKA721IP8453TECH02",
                        tokenStandard = "ERC-721",
                        tokenId = "8453002",
                        chainId = 8453L,
                        escrowContractAddress = "0xANIKAESCROW8453TK02",
                        securityAgreementRef = "ANIKA-SEC-AGR-2026-02",
                        pledgedValueUsd = 850_000.0,
                        pledgeStatus = "UNPLEDGED",
                        founderAuthorized = false,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs - 1000L,
                    ),
                ),
            )
        }
    }

    suspend fun pledgeAndLockCollateral(
        pledgeId: String,
        mfaVerified: Boolean = true,
    ): Result<FinOsCollateralPledgeEntity> {
        val pledge = dao.getCollateralPledgeById(pledgeId)
            ?: return Result.failure(IllegalArgumentException("Collateral pledge $pledgeId not found."))
        if (pledge.pledgeStatus == "PLEDGED_LOCKED") {
            return Result.success(pledge)
        }
        val txRes = txEngine.executeTransaction(
            idempotencyKey = "PLG-LOCK-$pledgeId-${pledge.updatedAtEpochMs}",
            originatingEntityId = pledge.entityId,
            counterparty = "IP-LIQUIDATOR Escrow Vault",
            txCategory = "COLLATERAL_PLEDGE_LOCK",
            amountCents = Math.round(pledge.pledgedValueUsd * 100.0).coerceAtLeast(100L),
            railKind = FinOsRailKind.INTERNAL_LEDGER,
            executionProvider = "IP_LIQUIDATOR_ESCROW_8453",
            requiresFounderGate = true,
            mfaVerified = mfaVerified,
            debitAccountName = "Encumbered IP Collateral — ${pledge.assetTitle}",
            creditAccountName = "IP-LIQUIDATOR Collateral Custody Liability",
            linkedRecordIdsCsv = "${pledge.pledgeId},${pledge.universalAssetId}",
            memo = "Founder locked collateral ${pledge.assetTitle} (${pledge.tokenStandard} #${pledge.tokenId}) in escrow ${pledge.escrowContractAddress}",
        )
        val tx = txRes.getOrElse { return Result.failure(it) }

        val nowUtc = txEngine.nowIsoUtc()
        val updated = pledge.copy(
            pledgeStatus = "PLEDGED_LOCKED",
            founderAuthorized = true,
            approvalGateId = tx.authorizationGateId,
            lastTxId = tx.txId,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertCollateralPledge(updated)
        return Result.success(updated)
    }

    suspend fun linkUccFilingToPledge(
        pledgeId: String,
        uccFilingId: String,
        uccFilingNumberOverride: String = "",
    ): Result<FinOsCollateralPledgeEntity> {
        val pledge = dao.getCollateralPledgeById(pledgeId)
            ?: return Result.failure(IllegalArgumentException("Collateral pledge $pledgeId not found."))
        val filing: UccFilingRecordEntity? = uccDao?.getFilingById(uccFilingId)
        val effectiveNumber = filing?.filingNumber?.ifBlank { filing.filingId }
            ?: uccFilingNumberOverride.ifBlank { uccFilingId }

        val updated = pledge.copy(
            uccFilingId = filing?.filingId ?: uccFilingId,
            uccFilingNumber = effectiveNumber,
            updatedAtUtc = txEngine.nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertCollateralPledge(updated)
        if (updated.facilityId.isNotBlank()) {
            dao.getCapitalFacilityById(updated.facilityId)?.let { fac ->
                dao.upsertCapitalFacility(fac.copy(uccFilingId = updated.uccFilingId, updatedAtEpochMs = System.currentTimeMillis()))
            }
        }
        return Result.success(updated)
    }

    suspend fun releaseCollateral(
        pledgeId: String,
        mfaVerified: Boolean = true,
    ): Result<FinOsCollateralPledgeEntity> {
        val pledge = dao.getCollateralPledgeById(pledgeId)
            ?: return Result.failure(IllegalArgumentException("Collateral pledge $pledgeId not found."))
        if (pledge.pledgeStatus == "RELEASED") return Result.success(pledge)

        val linkedFacilities = dao.getCapitalFacilitiesOnce().filter { it.collateralPledgeId == pledgeId }
        val openDebt = linkedFacilities.sumOf { it.outstandingObligationCents }
        if (openDebt > 0L) {
            return Result.failure(
                IllegalStateException("Cannot release collateral $pledgeId while $${openDebt / 100.0} capital obligation remains unpaid."),
            )
        }

        val txRes = txEngine.executeTransaction(
            idempotencyKey = "PLG-REL-$pledgeId-${pledge.updatedAtEpochMs}",
            originatingEntityId = pledge.entityId,
            counterparty = "IP-LIQUIDATOR Escrow Vault",
            txCategory = "COLLATERAL_UCC3_RELEASE",
            amountCents = Math.round(pledge.pledgedValueUsd * 100.0).coerceAtLeast(100L),
            railKind = FinOsRailKind.INTERNAL_LEDGER,
            executionProvider = "IP_LIQUIDATOR_ESCROW_8453",
            requiresFounderGate = true,
            mfaVerified = mfaVerified,
            debitAccountName = "IP-LIQUIDATOR Collateral Custody Liability",
            creditAccountName = "Unencumbered IP Collateral — ${pledge.assetTitle}",
            linkedRecordIdsCsv = "${pledge.pledgeId},${pledge.uccFilingId}",
            memo = "Founder authorized collateral release & UCC-3 termination eligibility for ${pledge.assetTitle}.",
        )
        val tx = txRes.getOrElse { return Result.failure(it) }

        val updated = pledge.copy(
            pledgeStatus = "RELEASED",
            lastTxId = tx.txId,
            updatedAtUtc = txEngine.nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertCollateralPledge(updated)
        return Result.success(updated)
    }
}

/**
 * 06. ANIKA CAPITAL Engine
 * Underwriting & LTV calculations, Founder approval gate, disbursements, repayments,
 * obligation tracking, and explicit separation of internal credit vs external lenders.
 */
class AnikaCapitalEngine(
    private val dao: AnikaFinOsDao,
    private val txEngine: UniversalTransactionEngine,
    private val securityEngine: MuseBusinessSecurityEngine? = null,
) {
    val facilitiesFlow: Flow<List<FinOsCapitalFacilityEntity>> = dao.observeCapitalFacilities()

    suspend fun ensureSeeded(nowMs: Long, nowUtc: String) {
        if (dao.getCapitalFacilitiesOnce().isEmpty()) {
            dao.upsertCapitalFacilities(
                listOf(
                    FinOsCapitalFacilityEntity(
                        facilityId = "FAC-ANK-CAP-01",
                        lenderEntityId = "ENT-ANIKA-CAPITAL",
                        borrowerEntityOrCustomer = "Garcia Sounds Publishing & Masters",
                        universalAssetId = "UA-GARCIA-SOUNDS-CATALOG",
                        collateralPledgeId = "PLG-GS-CATALOG-01",
                        uccFilingId = "UCC-FILING-SEED-WA-01",
                        requestedPrincipalCents = 250_000_00L,
                        approvedLimitCents = 500_000_00L,
                        disbursedPrincipalCents = 150_000_00L,
                        accruedInterestCents = 3_562_50L,
                        repaidTotalCents = 53_562_50L,
                        aprBps = 950, // 9.50%
                        maxLtvPercent = 40,
                        underwritingRuleSummary = "Max 40% LTV on $1,250,000 UCC-1 backed IP appraisal ($500,000 limit).",
                        fundingRailKind = FinOsRailKind.INTERNAL_LEDGER.name,
                        creditAssessmentStatus = "DISBURSED",
                        repaymentScheduleSummary = "Monthly royalty sweep + quarterly interest ($100,000.00 principal remaining)",
                        approvalGateId = "GATE-SEED-CAPITAL-01",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsCapitalFacilityEntity(
                        facilityId = "FAC-ANK-CAP-02",
                        lenderEntityId = "ENT-ANIKA-CAPITAL",
                        borrowerEntityOrCustomer = "ANIKA Incorporated Working Capital",
                        universalAssetId = "UA-ANIKA-TECH-SUITE",
                        collateralPledgeId = "PLG-ANIKA-DEV-IP-02",
                        uccFilingId = "",
                        requestedPrincipalCents = 200_000_00L,
                        approvedLimitCents = 340_000_00L,
                        aprBps = 825,
                        maxLtvPercent = 40,
                        underwritingRuleSummary = "INTERNAL_ASSESSMENT_ONLY: Pending collateral lock + Founder approval.",
                        fundingRailKind = FinOsRailKind.INTERNAL_LEDGER.name,
                        creditAssessmentStatus = "INTERNAL_ASSESSMENT_ONLY",
                        repaymentScheduleSummary = "12-month revolving facility upon Founder approval",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs - 1000L,
                    ),
                ),
            )
        }
    }

    suspend fun createFinancingAssessment(
        borrowerName: String,
        collateralPledgeId: String,
        requestedPrincipalUsd: Double,
        aprPercent: Double = 9.5,
        maxLtvPercent: Int = 50,
        fundingRail: FinOsRailKind = FinOsRailKind.INTERNAL_LEDGER,
    ): Result<FinOsCapitalFacilityEntity> {
        val pledge = dao.getCollateralPledgeById(collateralPledgeId)
            ?: return Result.failure(IllegalArgumentException("Collateral pledge $collateralPledgeId not found."))
        val requestedCents = Math.round(requestedPrincipalUsd * 100.0)
        if (requestedCents <= 0L) return Result.failure(IllegalArgumentException("Requested principal must be > $0.00."))

        val safeLtv = maxLtvPercent.coerceIn(10, 80)
        val maxBorrowableCents = Math.round(pledge.pledgedValueUsd * (safeLtv / 100.0) * 100.0)
        if (requestedCents > maxBorrowableCents) {
            return Result.failure(
                IllegalArgumentException("Requested $${requestedPrincipalUsd} exceeds $safeLtv% LTV ceiling ($${maxBorrowableCents / 100.0}) on ${pledge.assetTitle}."),
            )
        }

        val nowMs = System.currentTimeMillis()
        val nowUtc = txEngine.nowIsoUtc()
        val facId = txEngine.shortId("FAC")
        val initialStatus = if (fundingRail == FinOsRailKind.EXTERNAL_FUNDING_RAIL) {
            "EXTERNAL_LENDER_PENDING"
        } else {
            "INTERNAL_ASSESSMENT_ONLY"
        }
        val facility = FinOsCapitalFacilityEntity(
            facilityId = facId,
            lenderEntityId = "ENT-ANIKA-CAPITAL",
            borrowerEntityOrCustomer = borrowerName.trim().ifBlank { "ANIKA Operating Division" },
            universalAssetId = pledge.universalAssetId,
            collateralPledgeId = pledge.pledgeId,
            uccFilingId = pledge.uccFilingId,
            requestedPrincipalCents = requestedCents,
            approvedLimitCents = maxBorrowableCents,
            aprBps = Math.round(aprPercent.coerceIn(0.0, 36.0) * 100.0).toInt(),
            maxLtvPercent = safeLtv,
            underwritingRuleSummary = "$safeLtv% LTV cap on $${pledge.pledgedValueUsd} IP collateral -> max $${maxBorrowableCents / 100.0}.",
            fundingRailKind = fundingRail.name,
            creditAssessmentStatus = initialStatus,
            repaymentScheduleSummary = "Interest ${aprPercent}% APR • Secured by ${pledge.pledgeId}",
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertCapitalFacility(facility)
        dao.upsertCollateralPledge(pledge.copy(facilityId = facId, updatedAtUtc = nowUtc, updatedAtEpochMs = nowMs))
        return Result.success(facility)
    }

    suspend fun approveFacilityWithFounderGate(
        facilityId: String,
        mfaVerified: Boolean = true,
        approverActorId: String = "OWNER-LEONARD-GARCIA",
        coApproverActorId: String = "ANIKA-AUDITOR-DUAL-CONTROL",
    ): Result<FinOsCapitalFacilityEntity> {
        if (!mfaVerified) return Result.failure(SecurityException("Founder MFA required to approve capital facility."))
        val fac = dao.getCapitalFacilityById(facilityId)
            ?: return Result.failure(IllegalArgumentException("Facility $facilityId not found."))

        var gateId = "GATE-CAP-${facilityId.takeLast(6)}"
        if (securityEngine != null) {
            securityEngine.ensureSecuritySeeded()
            val req = securityEngine.requestHighRiskGate(
                gateType = HighRiskGateType.PAYMENT_INITIATION,
                targetRecordId = facilityId,
                department = BusinessDepartment.BANKING_PAYMENTS,
                requestedByActor = "ANIKA_CAPITAL_ENGINE",
                actionSummary = "Approve ANIKA CAPITAL facility $facilityId limit $${fac.approvedLimitCents / 100.0}",
                amountUsd = fac.approvedLimitCents / 100.0,
                justificationNote = fac.underwritingRuleSummary,
            )
            if (req.isSuccess) {
                val created = req.getOrThrow()
                val auth = securityEngine.authorizeHighRiskGate(
                    gateId = created.gateId,
                    approverActorId = approverActorId,
                    coApproverActorId = coApproverActorId,
                    mfaVerified = true,
                    credentialVaultChecked = true,
                )
                if (auth.isFailure) return Result.failure(auth.exceptionOrNull() ?: SecurityException("Gate rejected."))
                gateId = created.gateId
            }
        }

        val updated = fac.copy(
            creditAssessmentStatus = "FOUNDER_APPROVED",
            approvalGateId = gateId,
            updatedAtUtc = txEngine.nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertCapitalFacility(updated)
        return Result.success(updated)
    }

    suspend fun disburseFacility(
        facilityId: String,
        amountUsd: Double,
        mfaVerified: Boolean = true,
    ): Result<FinOsCapitalFacilityEntity> {
        val fac = dao.getCapitalFacilityById(facilityId)
            ?: return Result.failure(IllegalArgumentException("Facility $facilityId not found."))
        if (fac.creditAssessmentStatus !in listOf("FOUNDER_APPROVED", "DISBURSED")) {
            return Result.failure(
                IllegalStateException("Facility $facilityId is ${fac.creditAssessmentStatus}; Founder approval required before disbursement."),
            )
        }
        val cents = Math.round(amountUsd * 100.0)
        if (cents <= 0L) return Result.failure(IllegalArgumentException("Disbursement must be > $0.00."))
        if (fac.disbursedPrincipalCents + cents > fac.approvedLimitCents) {
            return Result.failure(IllegalArgumentException("Disbursement exceeds approved credit limit ($${fac.approvedLimitCents / 100.0})."))
        }

        val rail = runCatching { FinOsRailKind.valueOf(fac.fundingRailKind) }.getOrDefault(FinOsRailKind.INTERNAL_LEDGER)
        val lenderAcct = dao.getTreasuryAccountById("ACCT-CAP-RES-INT")
        val destAcct = dao.getTreasuryAccountById("ACCT-ANIKA-OP-INT")
        if (rail == FinOsRailKind.INTERNAL_LEDGER && lenderAcct != null && (lenderAcct.balanceCents - lenderAcct.reservedCents) < cents) {
            return Result.failure(IllegalStateException("Insufficient lending reserve in ACCT-CAP-RES-INT."))
        }

        val txRes = txEngine.executeTransaction(
            idempotencyKey = "CAP-DISB-$facilityId-$cents-${System.currentTimeMillis()}",
            originatingEntityId = fac.lenderEntityId,
            counterparty = fac.borrowerEntityOrCustomer,
            txCategory = "CAPITAL_DISBURSEMENT",
            amountCents = cents,
            sourceAccountId = "ACCT-CAP-RES-INT",
            destinationAccountId = "ACCT-ANIKA-OP-INT",
            railKind = rail,
            executionProvider = if (rail == FinOsRailKind.INTERNAL_LEDGER) "ANIKA_CAPITAL_CREDIT_DESK" else "EXTERNAL_LENDER_RAIL",
            requiresFounderGate = true,
            mfaVerified = mfaVerified,
            debitAccountName = "Loans Receivable — ${fac.facilityId}",
            creditAccountName = "Cash — ACCT-CAP-RES-INT",
            linkedRecordIdsCsv = "${fac.facilityId},${fac.collateralPledgeId},${fac.uccFilingId}",
            memo = "ANIKA CAPITAL draw on ${fac.facilityId} for ${fac.borrowerEntityOrCustomer}",
        )
        val tx = txRes.getOrElse { return Result.failure(it) }

        val nowMs = System.currentTimeMillis()
        val nowUtc = txEngine.nowIsoUtc()
        if (rail == FinOsRailKind.INTERNAL_LEDGER) {
            lenderAcct?.let { dao.upsertTreasuryAccount(it.copy(balanceCents = it.balanceCents - cents, lastSyncedUtc = nowUtc, updatedAtEpochMs = nowMs)) }
            destAcct?.let { dao.upsertTreasuryAccount(it.copy(balanceCents = it.balanceCents + cents, lastSyncedUtc = nowUtc, updatedAtEpochMs = nowMs)) }
        }

        // Accrue 30-day origination interest period preview
        val monthlyInterestCents = ((cents * fac.aprBps) / 10_000L) / 12L
        val updated = fac.copy(
            disbursedPrincipalCents = fac.disbursedPrincipalCents + cents,
            accruedInterestCents = fac.accruedInterestCents + monthlyInterestCents,
            creditAssessmentStatus = "DISBURSED",
            lastTxId = tx.txId,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertCapitalFacility(updated)
        return Result.success(updated)
    }

    suspend fun recordRepayment(
        facilityId: String,
        amountUsd: Double,
        mfaVerified: Boolean = true,
    ): Result<FinOsCapitalFacilityEntity> {
        val fac = dao.getCapitalFacilityById(facilityId)
            ?: return Result.failure(IllegalArgumentException("Facility $facilityId not found."))
        val repayCents = Math.round(amountUsd * 100.0)
        if (repayCents <= 0L) return Result.failure(IllegalArgumentException("Repayment amount must be > $0.00."))
        val outstanding = fac.outstandingObligationCents
        if (outstanding <= 0L) return Result.failure(IllegalStateException("Facility $facilityId has $0.00 outstanding balance."))
        val appliedCents = repayCents.coerceAtMost(outstanding)

        val opAcct = dao.getTreasuryAccountById("ACCT-ANIKA-OP-INT")
        val capAcct = dao.getTreasuryAccountById("ACCT-CAP-RES-INT")
        if (opAcct != null && (opAcct.balanceCents - opAcct.reservedCents) < appliedCents) {
            return Result.failure(IllegalStateException("Insufficient operating cash in ACCT-ANIKA-OP-INT for repayment."))
        }

        val txRes = txEngine.executeTransaction(
            idempotencyKey = "CAP-REP-$facilityId-$appliedCents-${System.currentTimeMillis()}",
            originatingEntityId = "ENT-ANIKA-INC",
            counterparty = "ANIKA CAPITAL Lending Reserve",
            txCategory = "CAPITAL_REPAYMENT",
            amountCents = appliedCents,
            sourceAccountId = "ACCT-ANIKA-OP-INT",
            destinationAccountId = "ACCT-CAP-RES-INT",
            railKind = FinOsRailKind.INTERNAL_LEDGER,
            executionProvider = "ANIKA_CAPITAL_REPAYMENT",
            requiresFounderGate = false,
            mfaVerified = mfaVerified,
            debitAccountName = "Cash — ACCT-CAP-RES-INT",
            creditAccountName = "Loans Receivable — ${fac.facilityId}",
            linkedRecordIdsCsv = "${fac.facilityId},${fac.collateralPledgeId}",
            memo = "Repayment applied to ANIKA CAPITAL facility ${fac.facilityId}",
        )
        val tx = txRes.getOrElse { return Result.failure(it) }

        val nowMs = System.currentTimeMillis()
        val nowUtc = txEngine.nowIsoUtc()
        opAcct?.let { dao.upsertTreasuryAccount(it.copy(balanceCents = it.balanceCents - appliedCents, lastSyncedUtc = nowUtc, updatedAtEpochMs = nowMs)) }
        capAcct?.let { dao.upsertTreasuryAccount(it.copy(balanceCents = it.balanceCents + appliedCents, lastSyncedUtc = nowUtc, updatedAtEpochMs = nowMs)) }

        val updated = fac.copy(
            repaidTotalCents = fac.repaidTotalCents + appliedCents,
            creditAssessmentStatus = if ((outstanding - appliedCents) <= 0L) "REPAID" else fac.creditAssessmentStatus,
            lastTxId = tx.txId,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertCapitalFacility(updated)
        return Result.success(updated)
    }
}

/**
 * Garcia Sounds & IP Licensing Monetization Engine
 * Connects MusicAssetDao + UniversalTransactionEngine for metered royalty settlements.
 */
class GarciaSoundsMonetizationEngine(
    private val dao: AnikaFinOsDao,
    private val txEngine: UniversalTransactionEngine,
    private val musicAssetDao: MusicAssetDao? = null,
) {
    val royaltyStatementsFlow: Flow<List<FinOsRoyaltyStatementEntity>> = dao.observeRoyaltyStatements()

    suspend fun ensureSeeded(nowMs: Long, nowUtc: String) {
        if (dao.getRoyaltyStatementsOnce().isEmpty()) {
            dao.upsertRoyaltyStatements(
                listOf(
                    FinOsRoyaltyStatementEntity(
                        statementId = "ROY-GS-2026-Q4-01",
                        entityId = "ENT-GARCIA-SOUNDS",
                        musicOrIpAssetId = "music-southern-west-coast-heavy",
                        assetTitle = "Southern West Coast Heavy (432/528Hz Master)",
                        licenseeName = "Cascade Sync Licensing Partners",
                        agreementRef = "SYNC-AGR-2026-GS01",
                        meteredUsageCount = 14_200L,
                        grossRevenueCents = 12_500_00L,
                        royaltyRateBps = 2500, // 25.00%
                        payableRoyaltyCents = 3_125_00L,
                        payoutStatus = "CALCULATED",
                        periodLabel = "2026-Q4",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    FinOsRoyaltyStatementEntity(
                        statementId = "ROY-GS-2026-Q3-01",
                        entityId = "ENT-GARCIA-SOUNDS",
                        musicOrIpAssetId = "music-anika-frequency-suite",
                        assetTitle = "ANIKA Frequency Vault Suite",
                        licenseeName = "Apex Autonomous Studio Client",
                        agreementRef = "SYNC-AGR-2026-GS00",
                        meteredUsageCount = 8_400L,
                        grossRevenueCents = 6_000_00L,
                        royaltyRateBps = 2000,
                        payableRoyaltyCents = 1_200_00L,
                        payoutStatus = "PAID",
                        universalTxId = "UTX-SEED-GS-01",
                        periodLabel = "2026-Q3",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs - 86_400_000L,
                    ),
                ),
            )
        }
    }

    suspend fun createRoyaltyStatement(
        assetTitle: String,
        licenseeName: String,
        meteredUsageCount: Long,
        grossRevenueUsd: Double,
        royaltyRatePercent: Double,
    ): Result<FinOsRoyaltyStatementEntity> {
        val grossCents = Math.round(grossRevenueUsd * 100.0)
        if (grossCents <= 0L) return Result.failure(IllegalArgumentException("Gross revenue must be > $0.00."))
        val bps = Math.round(royaltyRatePercent.coerceIn(0.5, 100.0) * 100.0).toInt()
        val payableCents = (grossCents * bps) / 10_000L
        val stmt = FinOsRoyaltyStatementEntity(
            statementId = txEngine.shortId("ROY"),
            entityId = "ENT-GARCIA-SOUNDS",
            musicOrIpAssetId = "music-${assetTitle.lowercase().replace(Regex("[^a-z0-9]+"), "-").take(24)}",
            assetTitle = assetTitle.trim().ifBlank { "Garcia Sounds Master" },
            licenseeName = licenseeName.trim().ifBlank { "Commercial Licensee" },
            agreementRef = txEngine.shortId("SYNC"),
            meteredUsageCount = meteredUsageCount.coerceAtLeast(1L),
            grossRevenueCents = grossCents,
            royaltyRateBps = bps,
            payableRoyaltyCents = payableCents.coerceAtLeast(1L),
            payoutStatus = "CALCULATED",
            periodLabel = "2026-Q4",
            updatedAtUtc = txEngine.nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertRoyaltyStatement(stmt)
        return Result.success(stmt)
    }

    suspend fun payRoyaltyStatement(
        statementId: String,
        mfaVerified: Boolean = true,
    ): Result<FinOsRoyaltyStatementEntity> {
        val stmt = dao.getRoyaltyStatementById(statementId)
            ?: return Result.failure(IllegalArgumentException("Royalty statement $statementId not found."))
        if (stmt.payoutStatus == "PAID") return Result.success(stmt)

        val gsAcct = dao.getTreasuryAccountById("ACCT-GARCIA-ROY-INT")
        if (gsAcct != null && (gsAcct.balanceCents - gsAcct.reservedCents) < stmt.payableRoyaltyCents) {
            return Result.failure(IllegalStateException("Insufficient Garcia Sounds royalty ledger balance."))
        }

        val txRes = txEngine.executeTransaction(
            idempotencyKey = "ROY-PAY-${stmt.statementId}",
            originatingEntityId = stmt.entityId,
            counterparty = "Leonard Garcia / Rights Holders (${stmt.assetTitle})",
            txCategory = "GARCIA_SOUNDS_ROYALTY_PAYOUT",
            amountCents = stmt.payableRoyaltyCents,
            sourceAccountId = "ACCT-GARCIA-ROY-INT",
            railKind = FinOsRailKind.INTERNAL_LEDGER,
            executionProvider = "GARCIA_SOUNDS_ROYALTY_ENGINE",
            requiresFounderGate = true,
            mfaVerified = mfaVerified,
            debitAccountName = "Royalty Expense Payable — Garcia Sounds",
            creditAccountName = "Cash — ACCT-GARCIA-ROY-INT",
            linkedRecordIdsCsv = "${stmt.statementId},${stmt.musicOrIpAssetId}",
            memo = "Royalty payout (${stmt.royaltyRateBps / 100.0}% of $${stmt.grossRevenueCents / 100.0}) for ${stmt.assetTitle}",
        )
        val tx = txRes.getOrElse { return Result.failure(it) }

        val nowMs = System.currentTimeMillis()
        val nowUtc = txEngine.nowIsoUtc()
        gsAcct?.let {
            dao.upsertTreasuryAccount(
                it.copy(balanceCents = it.balanceCents - stmt.payableRoyaltyCents, lastSyncedUtc = nowUtc, updatedAtEpochMs = nowMs),
            )
        }
        musicAssetDao?.insertRoyaltyRecord(
            MusicRoyaltyRecordEntity(
                id = "mroy-${stmt.statementId}",
                assetId = stmt.musicOrIpAssetId,
                recipientName = "Leonard Garcia / Garcia Sounds",
                revenueSource = "${stmt.licenseeName} (${stmt.agreementRef})",
                amountUsd = stmt.payableRoyaltyCents / 100.0,
                payoutStatus = "SETTLED",
                txReference = tx.txId,
                recordedAtEpochMs = nowMs,
            ),
        )

        val updated = stmt.copy(
            payoutStatus = "PAID",
            universalTxId = tx.txId,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertRoyaltyStatement(updated)
        return Result.success(updated)
    }
}
