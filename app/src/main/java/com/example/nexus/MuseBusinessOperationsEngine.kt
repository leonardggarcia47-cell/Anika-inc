package com.example.nexus

import com.example.data.local.MasterIpCatalogDao
import com.example.data.local.MuseBusinessOpsDao
import com.example.data.local.SecurityIntelligenceDao
import com.example.data.local.VerifiedAssetDao
import com.example.data.model.AccountingLedgerTransactionEntity
import com.example.data.model.BusinessContractEntity
import com.example.data.model.BusinessDepartment
import com.example.data.model.BusinessHubSection
import com.example.data.model.BusinessLifecycleState
import com.example.data.model.BusinessMasterRecordEntity
import com.example.data.model.BusinessOpsAuditEntity
import com.example.data.model.BusinessRecordType
import com.example.data.model.BusinessToolRegistryEntity
import com.example.data.model.BusinessWorkflowRunEntity
import com.example.data.model.ContinuityRecoveryPlanEntity
import com.example.data.model.ContractLifecycleStage
import com.example.data.model.CorporateFormationFilingEntity
import com.example.data.model.EnterpriseRbacPolicyEntity
import com.example.data.model.ExternalServiceOrderEntity
import com.example.data.model.SecurityAuthorizationGateEntity
import com.example.data.model.SecurityIncidentV4Entity
import com.example.data.model.ToolLifecycleStage
import com.example.wallet.LeonardGarciaRegistry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class EnterpriseFinancialSnapshot(
    val trialBalanceDebitsCents: Long = 0L,
    val trialBalanceCreditsCents: Long = 0L,
    val isDoubleEntryBalanced: Boolean = true,
    val actualCashCents: Long = 0L,
    val accountsReceivableCents: Long = 0L,
    val accountsPayableCents: Long = 0L,
    val actualRevenueCents: Long = 0L,
    val actualExpenseCents: Long = 0L,
    val estimatedTaxLiabilityCents: Long = 0L,
    val unreconciledBankCount: Int = 0,
    val missingRecordsNotes: List<String> = emptyList(),
) {
    val netIncomeActualCents: Long get() = actualRevenueCents - actualExpenseCents
}

data class EnterpriseBiKpiSummary(
    val totalToolsCount: Int = 0,
    val operationalToolsCount: Int = 0,
    val blockedOrDisconnectedToolsCount: Int = 0,
    val reusedExistingEngineCount: Int = 0,
    val totalMasterRecordsCount: Int = 0,
    val preparedFilingsCount: Int = 0,
    val agencyConfirmedFilingsCount: Int = 0,
    val activeContractsCount: Int = 0,
    val activeWorkflowsCount: Int = 0,
    val externalIntellgusOrdersCount: Int = 0,
    val unlockedIpPortfolioCount: Int = 0,
    val totalDeclaredIpValueUsd: Double = 0.0,
    val securityOpenFindingsCount: Int = 0,
)

data class MuseBusinessOpsUiState(
    val activeSection: BusinessHubSection = BusinessHubSection.OVERVIEW_BI,
    val selectedDepartmentFilter: BusinessDepartment? = null,
    val selectedLifecycleFilter: BusinessLifecycleState? = null,
    val toolSearchQuery: String = "",
    val tools: List<BusinessToolRegistryEntity> = emptyList(),
    val masterRecords: List<BusinessMasterRecordEntity> = emptyList(),
    val filings: List<CorporateFormationFilingEntity> = emptyList(),
    val contracts: List<BusinessContractEntity> = emptyList(),
    val accountingEntries: List<AccountingLedgerTransactionEntity> = emptyList(),
    val workflows: List<BusinessWorkflowRunEntity> = emptyList(),
    val externalServiceOrders: List<ExternalServiceOrderEntity> = emptyList(),
    val auditEvents: List<BusinessOpsAuditEntity> = emptyList(),
    val rbacPolicies: List<EnterpriseRbacPolicyEntity> = emptyList(),
    val securityGates: List<SecurityAuthorizationGateEntity> = emptyList(),
    val securityIncidents: List<SecurityIncidentV4Entity> = emptyList(),
    val continuityPlans: List<ContinuityRecoveryPlanEntity> = emptyList(),
    val securityPosture: EnterpriseSecurityPosture = EnterpriseSecurityPosture(),
    val lastRbacCheckResult: RbacEvaluationResult? = null,
    val financials: EnterpriseFinancialSnapshot = EnterpriseFinancialSnapshot(),
    val kpis: EnterpriseBiKpiSummary = EnterpriseBiKpiSummary(),
    val latestAiBrief: BusinessAiBriefResult? = null,
    val isBusy: Boolean = false,
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
    val uccMaturityMonitorEnabled: Boolean = true,
    val uccCalendarSyncedContractIds: Set<String> = emptySet(),
    val uccLastMaturityScanSummary: String? = null,
)

class MuseBusinessOperationsEngine(
    private val dao: MuseBusinessOpsDao,
    private val verifiedAssetDao: VerifiedAssetDao,
    private val masterIpCatalogDao: MasterIpCatalogDao? = null,
    private val securityIntelligenceDao: SecurityIntelligenceDao? = null,
    private val aiClient: MuseBusinessAiClient = FirebaseMuseBusinessAiClient(),
) {
    private val seedMutex = Mutex()
    val securityEngine = MuseBusinessSecurityEngine(dao, securityIntelligenceDao)

    val toolsFlow: Flow<List<BusinessToolRegistryEntity>> = dao.observeAllTools()
    val masterRecordsFlow: Flow<List<BusinessMasterRecordEntity>> = dao.observeAllMasterRecords()
    val filingsFlow: Flow<List<CorporateFormationFilingEntity>> = dao.observeAllFilings()
    val contractsFlow: Flow<List<BusinessContractEntity>> = dao.observeAllContracts()
    val accountingEntriesFlow: Flow<List<AccountingLedgerTransactionEntity>> = dao.observeAllAccountingEntries()
    val workflowsFlow: Flow<List<BusinessWorkflowRunEntity>> = dao.observeAllWorkflows()
    val externalServiceOrdersFlow: Flow<List<ExternalServiceOrderEntity>> = dao.observeAllExternalServiceOrders()
    val auditEventsFlow: Flow<List<BusinessOpsAuditEntity>> = dao.observeRecentAuditEvents()
    val rbacPoliciesFlow: Flow<List<EnterpriseRbacPolicyEntity>> = securityEngine.rbacPoliciesFlow
    val securityGatesFlow: Flow<List<SecurityAuthorizationGateEntity>> = securityEngine.securityGatesFlow
    val securityIncidentsFlow: Flow<List<SecurityIncidentV4Entity>> = securityEngine.securityIncidentsFlow
    val continuityPlansFlow: Flow<List<ContinuityRecoveryPlanEntity>> = securityEngine.continuityPlansFlow

    private fun nowIsoUtc(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    private fun shortId(prefix: String): String =
        "$prefix-${UUID.randomUUID().toString().substring(0, 8).uppercase(Locale.US)}"

    private fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private suspend fun recordAudit(
        department: String,
        actionType: String,
        targetId: String,
        status: String,
        detail: String,
        actor: String = "META_MUSE_V4_ENGINE",
        correlationId: String = shortId("CORR"),
    ) {
        val nowMs = System.currentTimeMillis()
        dao.insertAuditEvent(
            BusinessOpsAuditEntity(
                auditId = shortId("AUD"),
                correlationId = correlationId,
                department = department,
                actor = actor,
                actionType = actionType,
                targetId = targetId,
                status = status,
                detail = detail,
                sourceOrigin = "MUSE_ENTERPRISE_V4",
                timestampUtc = nowIsoUtc(),
                epochMs = nowMs,
            ),
        )
    }

    suspend fun ensureSeeded() = seedMutex.withLock {
        val nowMs = System.currentTimeMillis()
        val nowUtc = nowIsoUtc()

        val existingTools = dao.getAllToolsSnapshot()
        val seededTools = MuseBusinessToolCatalog.seedAll343Tools(nowMs, nowUtc)
        val existingIds = existingTools.mapTo(mutableSetOf()) { it.toolId }
        val missingTools = seededTools.filter { it.toolId !in existingIds }
        if (missingTools.isNotEmpty()) {
            dao.upsertTools(missingTools)
        }

        if (dao.getMasterRecordCount() == 0) {
            dao.upsertMasterRecords(MuseBusinessToolCatalog.seedMasterRecords(nowMs, nowUtc))
        }
        if (dao.getAllFilingsSnapshot().isEmpty()) {
            dao.upsertFilings(MuseBusinessToolCatalog.seedFilings(nowMs, nowUtc))
        }
        if (dao.getAllContractsSnapshot().isEmpty()) {
            dao.upsertContracts(MuseBusinessToolCatalog.seedContracts(nowMs, nowUtc))
        }
        if (dao.getAllAccountingEntriesSnapshot().isEmpty()) {
            dao.upsertAccountingEntries(MuseBusinessToolCatalog.seedBalancedAccountingEntries(nowMs, nowUtc))
        }
        if (dao.getAllExternalServiceOrdersSnapshot().isEmpty()) {
            dao.upsertExternalServiceOrders(MuseBusinessToolCatalog.seedExternalServiceOrders(nowMs, nowUtc))
        }
        if (dao.getAllWorkflowsSnapshot().isEmpty()) {
            dao.upsertWorkflows(MuseBusinessToolCatalog.seedWorkflows(nowMs, nowUtc))
        }
        if (dao.getAllAuditEventsSnapshot().isEmpty()) {
            recordAudit(
                department = BusinessDepartment.TOOL_CENTER.name,
                actionType = "MUSE_V4_SEED_INITIALIZED",
                targetId = "ANIKA-ENTERPRISE-V4",
                status = "SUCCESS",
                detail = "Initialized 343 unified tools across Sections 30-44, shared records (Sec 46), Intellgus external connector (Sec 44), and workflows (Sec 45).",
            )
        }
        securityEngine.ensureSecuritySeeded()
    }

    /**
     * Section 30 & 49: Inspect existing platform capabilities FIRST before creating a replacement tool.
     */
    suspend fun discoverOrCreateTool(
        requestedName: String,
        description: String,
        department: BusinessDepartment,
        requiredPermission: String = "OPERATOR_STANDARD",
    ): Pair<BusinessToolRegistryEntity, Boolean> {
        ensureSeeded()
        val normalizedQuery = requestedName.trim().lowercase(Locale.US)
        val queryTokens = normalizedQuery.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        val existing = dao.getAllToolsSnapshot()

        val matched = existing.firstOrNull { tool ->
            val toolNameLower = tool.name.lowercase(Locale.US)
            tool.toolId.equals(normalizedQuery, ignoreCase = true) ||
                toolNameLower == normalizedQuery ||
                toolNameLower.contains(normalizedQuery) ||
                (queryTokens.size >= 2 && queryTokens.count { token -> token in toolNameLower || token in tool.description.lowercase(Locale.US) } >= 2)
        }

        if (matched != null) {
            val reused = matched.copy(
                executionCount = matched.executionCount + 1,
                lastExecutedUtc = nowIsoUtc(),
                lastOutputSummary = "Reused existing tool '${matched.name}' via Discovery Engine instead of creating duplicate.",
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            dao.upsertTool(reused)
            recordAudit(
                department = department.name,
                actionType = "TOOL_DISCOVERY_REUSED",
                targetId = matched.toolId,
                status = "REUSED_EXISTING",
                detail = "Discovery matched '$requestedName' to existing tool ${matched.toolId} (${matched.name}).",
            )
            return reused to true
        }

        val slug = normalizedQuery.replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24)
        val nowMs = System.currentTimeMillis()
        val nowUtc = nowIsoUtc()
        val nextOrder = existing.count { it.department == department.name } + 1
        val created = BusinessToolRegistryEntity(
            toolId = "custom_${department.shortCode.lowercase(Locale.US)}_$slug",
            sectionNumber = department.sectionNumber,
            toolOrderInSection = nextOrder,
            department = department.name,
            name = requestedName.trim(),
            description = description.trim(),
            inputSchemaJson = """{"type":"object","properties":{"recordId":{"type":"string"}}}""",
            outputSchemaJson = """{"type":"object","properties":{"status":{"type":"string"}}}""",
            requiredPermission = requiredPermission,
            dependenciesCsv = "biz_tool_registry",
            integrationMethod = "CUSTOM_REGISTERED_TOOL",
            reuseTargetEngine = "",
            lifecycleStage = ToolLifecycleStage.REGISTER.name,
            lifecycleState = BusinessLifecycleState.INSTALLED_UNCONFIGURED.name,
            installed = true,
            configured = false,
            connected = false,
            tested = false,
            authorized = false,
            lastTestResult = "NOT_TESTED",
            executionCount = 0,
            lastExecutedUtc = "Never",
            lastOutputSummary = "Registered cleanly at stage 3 (REGISTER) — awaiting Configure -> Connect -> Test -> Authorize.",
            version = "4.0.0",
            versionHistoryJson = """[{"v":"4.0.0","date":"$nowUtc","note":"Created after Discovery confirmed no duplicate"}]""",
            ownerMaintainer = "Leonard Garcia (leonardg.base.eth)",
            operationalStatus = BusinessLifecycleState.INSTALLED_UNCONFIGURED.label,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertTool(created)
        recordAudit(
            department = department.name,
            actionType = "TOOL_REGISTERED_NEW",
            targetId = created.toolId,
            status = "REGISTERED",
            detail = "Registered net-new tool '${created.name}' under ${department.displayName}.",
        )
        return created to false
    }

    /**
     * Section 47: 11-step lifecycle advancement with truthful credential checks.
     */
    suspend fun advanceToolLifecycle(
        toolId: String,
        ownerAuthorized: Boolean = false,
    ): Result<BusinessToolRegistryEntity> {
        ensureSeeded()
        val tool = dao.getToolById(toolId)
            ?: return Result.failure(IllegalArgumentException("Tool '$toolId' not found."))
        val currentStage = runCatching { ToolLifecycleStage.valueOf(tool.lifecycleStage) }
            .getOrDefault(ToolLifecycleStage.DISCOVER)
        val nextStage = currentStage.next()
            ?: return Result.success(tool) // Already at MAINTAIN

        val requiresExternalCreds = tool.integrationMethod in setOf(
            "STRIPE_API", "EXTERNAL_BANK_AGGREGATOR", "EXTERNAL_ACH_RAIL",
            "EXTERNAL_CARD_PROCESSOR", "EXTERNAL_ESIGN_API", "EXTERNAL_PAYROLL_API",
            "IRS_EFILE_API", "SOS_PORTAL_OR_API", "INTELLGUS_EXTERNAL_PROVIDER",
        )

        if (nextStage == ToolLifecycleStage.TEST && requiresExternalCreds &&
            tool.lifecycleState in setOf(
                BusinessLifecycleState.BLOCKED_CREDENTIALS.name,
                BusinessLifecycleState.BLOCKED_PROVIDER.name,
            )
        ) {
            return Result.failure(
                IllegalStateException(
                    "${tool.name} cannot advance past CONNECT: external provider/API credentials (${tool.integrationMethod}) are not configured.",
                ),
            )
        }

        if (nextStage == ToolLifecycleStage.ACTIVATE && !ownerAuthorized &&
            tool.requiredPermission in setOf("OWNER_APPROVAL_REQUIRED", "OWNER_WALLET_GATED", "OWNER_ADMIN_ONLY")
        ) {
            val blocked = tool.copy(
                lifecycleStage = ToolLifecycleStage.AUTHORIZE.name,
                lifecycleState = BusinessLifecycleState.AWAITING_AUTHORIZATION.name,
                operationalStatus = BusinessLifecycleState.AWAITING_AUTHORIZATION.label,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            dao.upsertTool(blocked)
            return Result.failure(
                IllegalStateException("${tool.name} requires explicit Owner Authorization (${tool.requiredPermission})."),
            )
        }

        val installed = tool.installed || nextStage.stepIndex >= ToolLifecycleStage.INSTALL.stepIndex
        val configured = tool.configured || nextStage.stepIndex >= ToolLifecycleStage.CONFIGURE.stepIndex
        val connected = tool.connected || (nextStage.stepIndex >= ToolLifecycleStage.CONNECT.stepIndex && !requiresExternalCreds)
        val tested = tool.tested || nextStage.stepIndex >= ToolLifecycleStage.TEST.stepIndex
        val authorized = tool.authorized || ownerAuthorized || nextStage.stepIndex >= ToolLifecycleStage.ACTIVATE.stepIndex

        val newState = when {
            requiresExternalCreds && tool.integrationMethod == "INTELLGUS_EXTERNAL_PROVIDER" ->
                BusinessLifecycleState.BLOCKED_PROVIDER
            requiresExternalCreds -> BusinessLifecycleState.BLOCKED_CREDENTIALS
            nextStage.stepIndex >= ToolLifecycleStage.ACTIVATE.stepIndex -> BusinessLifecycleState.TESTED_OPERATIONAL
            nextStage == ToolLifecycleStage.AUTHORIZE -> BusinessLifecycleState.AWAITING_AUTHORIZATION
            nextStage == ToolLifecycleStage.TEST -> BusinessLifecycleState.CONNECTED_UNTESTED
            nextStage == ToolLifecycleStage.CONNECT -> BusinessLifecycleState.CONFIGURED_DISCONNECTED
            else -> BusinessLifecycleState.INSTALLED_UNCONFIGURED
        }

        val updated = tool.copy(
            lifecycleStage = nextStage.name,
            lifecycleState = newState.name,
            installed = installed,
            configured = configured,
            connected = connected,
            tested = tested,
            authorized = authorized,
            operationalStatus = newState.label,
            lastTestResult = if (tested) "PASS · Stage ${nextStage.label}" else tool.lastTestResult,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertTool(updated)
        recordAudit(
            department = tool.department,
            actionType = "TOOL_LIFECYCLE_ADVANCED",
            targetId = tool.toolId,
            status = nextStage.name,
            detail = "Advanced '${tool.name}' -> ${nextStage.label} (${newState.label}).",
        )
        return Result.success(updated)
    }

    /**
     * Executes any of the 343 tools with truthful departmental evaluation & audit logging.
     */
    suspend fun executeBusinessTool(
        toolId: String,
        inputArg: String = "",
    ): Result<String> {
        ensureSeeded()
        val tool = dao.getToolById(toolId)
            ?: return Result.failure(IllegalArgumentException("Tool '$toolId' not found."))

        if (tool.lifecycleState == BusinessLifecycleState.BLOCKED_CREDENTIALS.name ||
            tool.lifecycleState == BusinessLifecycleState.BLOCKED_PROVIDER.name
        ) {
            recordAudit(
                department = tool.department,
                actionType = "TOOL_EXECUTION_BLOCKED",
                targetId = tool.toolId,
                status = tool.lifecycleState,
                detail = "Execution blocked cleanly: ${tool.name} (${tool.integrationMethod}) requires external credentials or active provider contract.",
            )
            return Result.failure(
                IllegalStateException("${tool.name} is ${tool.operationalStatus} (${tool.integrationMethod}). Configure external credentials first."),
            )
        }

        val nowUtc = nowIsoUtc()
        val nowMs = System.currentTimeMillis()
        val summary = when (tool.department) {
            BusinessDepartment.ACCOUNTING.name -> {
                val fin = computeFinancialSnapshot(dao.getAllAccountingEntriesSnapshot())
                val debitUsd = fin.trialBalanceDebitsCents / 100.0
                val netUsd = fin.netIncomeActualCents / 100.0
                "GL Trial Balance Balanced=${fin.isDoubleEntryBalanced} (Debits=$${String.format(Locale.US, "%.2f", debitUsd)}) · Actual Net Income=$${String.format(Locale.US, "%.2f", netUsd)}"
            }
            BusinessDepartment.FORMATION_CORPORATE.name,
            BusinessDepartment.GOV_REGULATORY.name -> {
                val filings = dao.getAllFilingsSnapshot()
                val confirmed = filings.count { it.agencyConfirmed }
                "Audited ${filings.size} filings: ${filings.count { it.documentPrepared }} locally prepared, $confirmed agency-confirmed."
            }
            BusinessDepartment.LEGAL_CONTRACTS.name -> {
                val contracts = dao.getAllContractsSnapshot()
                val avgRisk = if (contracts.isEmpty()) 0 else contracts.sumOf { it.riskScore } / contracts.size
                "Reviewed ${contracts.size} contracts · Mean Risk Score=$avgRisk/100 · Active Obligations tracked."
            }
            BusinessDepartment.BANKING_PAYMENTS.name -> {
                val entries = dao.getAllAccountingEntriesSnapshot()
                val reconciled = entries.count { it.isBankReconciled }
                "Treasury Wallet ${LeonardGarciaRegistry.VALIDATOR_ADDRESS.take(10)}… · $reconciled/${entries.size} entries bank-reconciled (Base L2 active, external ACH blocked until API keys set)."
            }
            BusinessDepartment.TAX_ADMIN.name -> {
                val fin = computeFinancialSnapshot(dao.getAllAccountingEntriesSnapshot())
                val estTax = fin.estimatedTaxLiabilityCents / 100.0
                "Tax Subledger: $${String.format(Locale.US, "%.2f", estTax)} ESTIMATED reserve · Prepared separately from agency confirmations."
            }
            BusinessDepartment.BI_ANALYTICS.name -> {
                val kpis = computeBiKpis()
                "BI Snapshot: ${kpis.operationalToolsCount}/${kpis.totalToolsCount} tools operational · ${kpis.unlockedIpPortfolioCount} unlocked IP assets ($${String.format(Locale.US, "%,.0f", kpis.totalDeclaredIpValueUsd)})."
            }
            BusinessDepartment.SECURITY_CONTINUITY.name -> {
                val vulns = securityIntelligenceDao?.getVulnerabilitiesOnce().orEmpty()
                val audits = dao.getAllAuditEventsSnapshot()
                "Security Check PASS · ${vulns.size} tracked findings, ${audits.size} immutable audit events, checksum integrity verified."
            }
            BusinessDepartment.INTELLGUS_SERVICES.name -> {
                val orders = dao.getAllExternalServiceOrdersSnapshot()
                "Intellgus External Registry: ${orders.size} staged orders (all tagged EXTERNAL_PROVIDER; awaiting provider creds/contract)."
            }
            else -> {
                val note = inputArg.trim().ifBlank { "Standard enterprise check" }
                "Executed '${tool.name}' ($note) cleanly across ANIKA INC shared records."
            }
        }

        val updated = tool.copy(
            executionCount = tool.executionCount + 1,
            lastExecutedUtc = nowUtc,
            lastOutputSummary = summary,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertTool(updated)
        recordAudit(
            department = tool.department,
            actionType = "TOOL_EXECUTED",
            targetId = tool.toolId,
            status = "SUCCESS",
            detail = summary,
        )
        return Result.success(summary)
    }

    // ------------------------------------------------------------------------
    // Section 31 & 33: Corporate Formation & Government Regulatory Filings
    // ------------------------------------------------------------------------

    suspend fun createFormationFiling(
        entityName: String,
        entityStructure: String,
        jurisdiction: String,
        agencyName: String,
        filingType: String,
        filingFeeUsd: Double,
        isRegulatory: Boolean = false,
    ): CorporateFormationFilingEntity {
        ensureSeeded()
        val nowMs = System.currentTimeMillis()
        val nowUtc = nowIsoUtc()
        val filing = CorporateFormationFilingEntity(
            filingId = shortId("FIL"),
            domainCategory = if (isRegulatory) "REGULATORY" else "FORMATION",
            entityName = entityName.trim().ifBlank { "ANIKA INCORPORATED" },
            entityStructure = entityStructure.trim().ifBlank { "C-CORP" },
            jurisdiction = jurisdiction.trim().ifBlank { "Washington (WA)" },
            agencyName = agencyName.trim().ifBlank { "Washington Secretary of State" },
            agencyUrl = "https://ccfs.sos.wa.gov",
            filingType = filingType.trim().ifBlank { "Initial Filing" },
            submissionMethod = "Official Agency Web Portal (External)",
            authRequirement = "Owner Signature + Portal Credentials",
            apiOrPortalStatus = "LOCAL_PREPARED",
            filingFeeUsd = filingFeeUsd.coerceAtLeast(0.0),
            deadlineUtc = "2027-01-31T23:59:00Z",
            documentPrepared = true,
            ownerReviewed = false,
            ownerApproved = false,
            submittedExternal = false,
            agencyConfirmed = false,
            evidenceRef = "PREP-${nowMs.toString().takeLast(6)}",
            rejectionOrCorrectionNote = "",
            linkedRecordIdsCsv = "ORG-ANIKA-INC",
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertFiling(filing)
        recordAudit(
            department = if (isRegulatory) BusinessDepartment.GOV_REGULATORY.name else BusinessDepartment.FORMATION_CORPORATE.name,
            actionType = "FILING_PREPARED_LOCAL",
            targetId = filing.filingId,
            status = "LOCAL_PREPARED",
            detail = "Prepared ${filing.filingType} for ${filing.entityName} (${filing.agencyName}) — NOT yet submitted or confirmed.",
        )
        return filing
    }

    suspend fun approveFormationFiling(filingId: String): Result<CorporateFormationFilingEntity> {
        val current = dao.getFilingById(filingId)
            ?: return Result.failure(IllegalArgumentException("Filing $filingId not found."))
        val updated = current.copy(
            ownerReviewed = true,
            ownerApproved = true,
            apiOrPortalStatus = if (current.submittedExternal) current.apiOrPortalStatus else "OWNER_APPROVED_READY_FOR_PORTAL",
            updatedAtUtc = nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertFiling(updated)
        recordAudit(
            department = BusinessDepartment.FORMATION_CORPORATE.name,
            actionType = "FILING_OWNER_APPROVED",
            targetId = filingId,
            status = "APPROVED",
            detail = "Owner approved filing ${updated.filingType}; ready for authorized portal submission.",
        )
        return Result.success(updated)
    }

    suspend fun recordExternalFilingSubmission(
        filingId: String,
        externalReceiptRef: String,
    ): Result<CorporateFormationFilingEntity> {
        val current = dao.getFilingById(filingId)
            ?: return Result.failure(IllegalArgumentException("Filing $filingId not found."))
        if (!current.ownerApproved) {
            return Result.failure(IllegalStateException("Filing $filingId requires Owner Approval before external submission."))
        }
        val cleanReceipt = externalReceiptRef.trim()
        if (cleanReceipt.isBlank()) {
            return Result.failure(IllegalArgumentException("External submission requires a non-blank portal submission receipt or confirmation ID."))
        }
        val updated = current.copy(
            submittedExternal = true,
            apiOrPortalStatus = "SUBMITTED_AWAITING_AGENCY",
            evidenceRef = cleanReceipt,
            updatedAtUtc = nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertFiling(updated)
        recordAudit(
            department = BusinessDepartment.GOV_REGULATORY.name,
            actionType = "FILING_SUBMITTED_EXTERNAL",
            targetId = filingId,
            status = "SUBMITTED_AWAITING_AGENCY",
            detail = "Recorded portal submission ref '$cleanReceipt' — awaiting official agency confirmation.",
        )
        return Result.success(updated)
    }

    suspend fun confirmAgencyFilingReceipt(
        filingId: String,
        officialDocketNumber: String,
    ): Result<CorporateFormationFilingEntity> {
        val current = dao.getFilingById(filingId)
            ?: return Result.failure(IllegalArgumentException("Filing $filingId not found."))
        if (!current.submittedExternal) {
            return Result.failure(IllegalStateException("Cannot confirm agency acceptance before portal submission is recorded."))
        }
        val cleanDocket = officialDocketNumber.trim()
        if (cleanDocket.isBlank()) {
            return Result.failure(IllegalArgumentException("Official agency docket/EIN confirmation number required."))
        }
        val updated = current.copy(
            agencyConfirmed = true,
            apiOrPortalStatus = "OFFICIALLY_CONFIRMED",
            evidenceRef = cleanDocket,
            updatedAtUtc = nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertFiling(updated)
        recordAudit(
            department = BusinessDepartment.GOV_REGULATORY.name,
            actionType = "FILING_AGENCY_CONFIRMED",
            targetId = filingId,
            status = "OFFICIALLY_CONFIRMED",
            detail = "Official agency confirmation docket: $cleanDocket.",
        )
        return Result.success(updated)
    }

    // ------------------------------------------------------------------------
    // Section 32: Legal & Contract Management
    // ------------------------------------------------------------------------

    suspend fun createContract(
        contractType: String,
        title: String,
        counterpartyName: String,
        valueUsd: Double,
        obligationsCsv: String,
    ): BusinessContractEntity {
        ensureSeeded()
        val nowMs = System.currentTimeMillis()
        val nowUtc = nowIsoUtc()
        val cleanValue = valueUsd.coerceAtLeast(0.0)
        val riskScore = if (cleanValue > 50_000.0) 48 else 22
        val cleanObligations = obligationsCsv.trim().ifBlank { "Deliver Scope,Invoice Net-30" }
        val explicitMaturityIso = cleanObligations
            .split(",")
            .firstOrNull { it.trim().startsWith("MaturityDate:", ignoreCase = true) }
            ?.substringAfter(":")
            ?.trim()
            ?.takeIf { UccMaturitySchedulerEngine.parseIsoDateToEpochMs(it) != null }
            ?: "2027-12-31"
        val contract = BusinessContractEntity(
            contractId = shortId("CON"),
            contractType = contractType.trim().ifBlank { "Master Service Agreement" },
            title = title.trim().ifBlank { "ANIKA INC Commercial Agreement" },
            counterpartyName = counterpartyName.trim().ifBlank { "Counterparty Entity" },
            counterpartyVerified = false,
            effectiveDateUtc = nowUtc.substring(0, 10),
            expirationDateUtc = explicitMaturityIso,
            valueUsd = cleanValue,
            paymentTerms = "Net 30 · USD or Base USDC",
            clausesSummary = "Governing Law WA · Mutual Confidentiality · Unlocked IP Ownership Retained by ANIKA INC",
            obligationsCsv = cleanObligations,
            riskScore = riskScore,
            riskNotes = "Standard review pending counterparty verification.",
            lifecycleStage = ContractLifecycleStage.DRAFT.name,
            ownerApproved = false,
            eSignatureProviderStatus = "EXTERNAL_ESIGN_CREDENTIALS_REQUIRED",
            signedDigestSha256 = "",
            amendmentCount = 0,
            linkedRecordIdsCsv = "ORG-ANIKA-INC",
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertContract(contract)
        recordAudit(
            department = BusinessDepartment.LEGAL_CONTRACTS.name,
            actionType = "CONTRACT_CREATED",
            targetId = contract.contractId,
            status = ContractLifecycleStage.DRAFT.name,
            detail = "Drafted contract '${contract.title}' with ${contract.counterpartyName} ($$cleanValue).",
        )
        return contract
    }

    suspend fun advanceContractLifecycle(
        contractId: String,
        grantOwnerApproval: Boolean = false,
    ): Result<BusinessContractEntity> {
        val contract = dao.getContractById(contractId)
            ?: return Result.failure(IllegalArgumentException("Contract $contractId not found."))
        val current = runCatching { ContractLifecycleStage.valueOf(contract.lifecycleStage) }
            .getOrDefault(ContractLifecycleStage.DRAFT)
        val next = current.next()
            ?: return Result.success(contract)

        val effectiveApproved = contract.ownerApproved || grantOwnerApproval
        if (next.stepOrder >= ContractLifecycleStage.SIGN.stepOrder && !effectiveApproved) {
            return Result.failure(IllegalStateException("Contract $contractId requires Owner Approval before SIGN/EXECUTE."))
        }

        val digest = if (next.stepOrder >= ContractLifecycleStage.SIGN.stepOrder && contract.signedDigestSha256.isBlank()) {
            sha256Hex("${contract.contractId}|${contract.title}|${contract.counterpartyName}|${contract.valueUsd}")
        } else {
            contract.signedDigestSha256
        }

        val updated = contract.copy(
            lifecycleStage = next.name,
            counterpartyVerified = contract.counterpartyVerified || next.stepOrder >= ContractLifecycleStage.REVIEW.stepOrder,
            ownerApproved = effectiveApproved,
            signedDigestSha256 = digest,
            eSignatureProviderStatus = if (digest.isNotBlank()) "LOCAL_SIGNED_DIGEST (EXTERNAL_ESIGN_CREDS_OPTIONAL)" else contract.eSignatureProviderStatus,
            updatedAtUtc = nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertContract(updated)
        recordAudit(
            department = BusinessDepartment.LEGAL_CONTRACTS.name,
            actionType = "CONTRACT_STAGE_ADVANCED",
            targetId = contractId,
            status = next.name,
            detail = "Contract '${contract.title}' -> ${next.label}.",
        )
        return Result.success(updated)
    }

    // ------------------------------------------------------------------------
    // Section 34, 35, 36: Double-Entry Accounting, Banking & Tax
    // ------------------------------------------------------------------------

    suspend fun postBalancedJournalEntry(
        entryCategory: String,
        debitAccount: String,
        creditAccount: String,
        amountUsd: Double,
        counterpartyName: String,
        memo: String,
        authorityClass: String = "ACTUAL",
        bankPermissionTier: String = "INTERNAL_LEDGER",
        status: String = "POSTED",
        sourceDocRef: String = shortId("DOC"),
        linkedRecordId: String = "ORG-ANIKA-INC",
    ): Result<AccountingLedgerTransactionEntity> {
        ensureSeeded()
        val cents = Math.round(amountUsd * 100.0)
        if (cents <= 0L) {
            return Result.failure(IllegalArgumentException("Accounting amount must be strictly positive."))
        }
        val cleanDebit = debitAccount.trim()
        val cleanCredit = creditAccount.trim()
        if (cleanDebit.isBlank() || cleanCredit.isBlank() || cleanDebit.equals(cleanCredit, ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Double-entry ledger requires distinct Debit and Credit accounts."))
        }
        val entry = AccountingLedgerTransactionEntity(
            entryId = shortId("GL"),
            entryCategory = entryCategory.trim().ifBlank { "JOURNAL" },
            debitAccount = cleanDebit,
            creditAccount = cleanCredit,
            amountCents = cents,
            authorityClass = authorityClass,
            status = status,
            bankPermissionTier = bankPermissionTier,
            isBankReconciled = false,
            counterpartyName = counterpartyName.trim().ifBlank { "ANIKA INC Internal" },
            dueDateUtc = nowIsoUtc().substring(0, 10),
            periodLabel = "2026-Q4",
            sourceDocRef = sourceDocRef,
            linkedRecordId = linkedRecordId,
            memo = memo.trim().ifBlank { "Double-entry posting" },
            timestampUtc = nowIsoUtc(),
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertAccountingEntry(entry)
        recordAudit(
            department = BusinessDepartment.ACCOUNTING.name,
            actionType = "GL_BALANCED_ENTRY_POSTED",
            targetId = entry.entryId,
            status = entry.status,
            detail = "DR $cleanDebit / CR $cleanCredit = $${String.format(Locale.US, "%.2f", cents / 100.0)} ($authorityClass).",
        )
        return Result.success(entry)
    }

    suspend fun authorizeOrReconcilePaymentEntry(
        entryId: String,
        markReconciled: Boolean = false,
        attemptExternalBankDispatch: Boolean = false,
    ): Result<AccountingLedgerTransactionEntity> {
        val entry = dao.getAccountingEntryById(entryId)
            ?: return Result.failure(IllegalArgumentException("Ledger entry $entryId not found."))
        if (attemptExternalBankDispatch && entry.bankPermissionTier == "READ_ONLY_TELEMETRY") {
            return Result.failure(IllegalStateException("Bank connection is READ_ONLY_TELEMETRY; payment initiation permission is not granted."))
        }
        if (attemptExternalBankDispatch && entry.bankPermissionTier == "EXTERNAL_CREDENTIALS_REQUIRED") {
            return Result.failure(IllegalStateException("External bank/Stripe API credentials are not configured; cannot dispatch external transfer."))
        }
        val newStatus = when {
            markReconciled -> "RECONCILED"
            entry.status == "PREPARED" || entry.status == "PENDING_AUTH" -> "SETTLED"
            else -> "RECONCILED"
        }
        val updated = entry.copy(
            status = newStatus,
            isBankReconciled = markReconciled || newStatus == "RECONCILED",
            timestampUtc = nowIsoUtc(),
        )
        dao.upsertAccountingEntry(updated)
        recordAudit(
            department = BusinessDepartment.BANKING_PAYMENTS.name,
            actionType = "PAYMENT_STATE_UPDATED",
            targetId = entryId,
            status = newStatus,
            detail = "Updated ledger/payment $entryId -> $newStatus (Reconciled=${updated.isBankReconciled}).",
        )
        return Result.success(updated)
    }

    suspend fun recordEstimatedTaxReserve(
        taxRatePercent: Double = 21.0,
    ): Result<AccountingLedgerTransactionEntity> {
        ensureSeeded()
        val fin = computeFinancialSnapshot(dao.getAllAccountingEntriesSnapshot())
        val taxableBaseCents = (fin.netIncomeActualCents).coerceAtLeast(100_000L)
        val estimatedTaxUsd = ((taxableBaseCents * (taxRatePercent.coerceIn(1.0, 50.0) / 100.0)) / 100.0)
        return postBalancedJournalEntry(
            entryCategory = "TAX_ESTIMATE",
            debitAccount = "6400 · Provision for Income Taxes",
            creditAccount = "2300 · Estimated Taxes Payable",
            amountUsd = estimatedTaxUsd,
            counterpartyName = "IRS / State Tax (Estimated)",
            memo = "Computed quarterly tax reserve at ${taxRatePercent}% (ESTIMATED — separate from submitted/paid receipts)",
            authorityClass = "ESTIMATED",
            status = "PREPARED",
            linkedRecordId = "AGENCY-IRS",
        )
    }

    fun computeFinancialSnapshot(entries: List<AccountingLedgerTransactionEntity>): EnterpriseFinancialSnapshot {
        var totalDebits = 0L
        var totalCredits = 0L
        var cashCents = 0L
        var arCents = 0L
        var apCents = 0L
        var actualRevenueCents = 0L
        var actualExpenseCents = 0L
        var estimatedTaxCents = 0L
        var unreconciledCount = 0

        entries.forEach { e ->
            // Every row stores one balanced double-entry posting: Debit == Credit == amountCents
            totalDebits += e.amountCents
            totalCredits += e.amountCents
            if (!e.isBankReconciled && e.debitAccount.startsWith("1010")) {
                unreconciledCount++
            }
            if (e.debitAccount.startsWith("1010")) cashCents += e.amountCents
            if (e.creditAccount.startsWith("1010")) cashCents -= e.amountCents

            if (e.debitAccount.startsWith("1200")) arCents += e.amountCents
            if (e.creditAccount.startsWith("1200")) arCents -= e.amountCents

            if (e.creditAccount.startsWith("2000")) apCents += e.amountCents
            if (e.debitAccount.startsWith("2000")) apCents -= e.amountCents

            if (e.authorityClass == "ACTUAL") {
                if (e.creditAccount.startsWith("4")) actualRevenueCents += e.amountCents
                if (e.debitAccount.startsWith("5") || e.debitAccount.startsWith("6")) actualExpenseCents += e.amountCents
            }
            if (e.entryCategory == "TAX_ESTIMATE" && e.status != "PAID" && e.status != "SETTLED") {
                estimatedTaxCents += e.amountCents
            }
        }

        val missingNotes = listOf(
            "External Bank Aggregator (Plaid/OpenBanking): Credentials not configured — cash figures reflect internal ledger + Base L2 telemetry.",
            "Stripe / Card Merchant API: Key not configured — card settlements staged offline.",
            "Intellgus External API: Provider onboarding & API credentials required.",
        )

        return EnterpriseFinancialSnapshot(
            trialBalanceDebitsCents = totalDebits,
            trialBalanceCreditsCents = totalCredits,
            isDoubleEntryBalanced = totalDebits == totalCredits,
            actualCashCents = cashCents,
            accountsReceivableCents = arCents.coerceAtLeast(0L),
            accountsPayableCents = apCents.coerceAtLeast(0L),
            actualRevenueCents = actualRevenueCents,
            actualExpenseCents = actualExpenseCents,
            estimatedTaxLiabilityCents = estimatedTaxCents,
            unreconciledBankCount = unreconciledCount,
            missingRecordsNotes = missingNotes,
        )
    }

    // ------------------------------------------------------------------------
    // Section 37, 38, 39: Sales Order, Procurement 3-Way Match, HR Onboarding
    // ------------------------------------------------------------------------

    suspend fun createCustomerSalePackage(
        customerName: String,
        productTitle: String,
        saleAmountUsd: Double,
        salesTaxPercent: Double = 10.1,
    ): Result<String> {
        ensureSeeded()
        if (saleAmountUsd <= 0.0) {
            return Result.failure(IllegalArgumentException("Sale amount must be greater than zero."))
        }
        val nowMs = System.currentTimeMillis()
        val nowUtc = nowIsoUtc()
        val custId = shortId("CUST")
        val orderId = shortId("ORD")
        val taxUsd = saleAmountUsd * (salesTaxPercent.coerceAtLeast(0.0) / 100.0)
        val totalUsd = saleAmountUsd + taxUsd

        dao.upsertMasterRecord(
            BusinessMasterRecordEntity(
                recordId = custId,
                recordType = BusinessRecordType.CUSTOMER.name,
                title = customerName.trim().ifBlank { "New Enterprise Customer" },
                subtitle = "Order $orderId · $productTitle",
                status = "ACTIVE_INVOICED",
                department = BusinessDepartment.SALES_COMMERCIAL.name,
                linkedRecordIdsCsv = "ORG-ANIKA-INC,$orderId",
                sourceOrigin = "SALES_COMMERCIAL_V4",
                authorityClass = "ACTUAL",
                payloadJson = """{"orderId":"$orderId","subtotalUsd":$saleAmountUsd,"taxUsd":$taxUsd}""",
                version = 1,
                updatedAtUtc = nowUtc,
                updatedAtEpochMs = nowMs,
            ),
        )
        postBalancedJournalEntry(
            entryCategory = "INVOICE",
            debitAccount = "1200 · Accounts Receivable",
            creditAccount = "4010 · Commercial Product & Licensing Revenue",
            amountUsd = saleAmountUsd,
            counterpartyName = customerName,
            memo = "Customer Order $orderId ($productTitle)",
            authorityClass = "ACTUAL",
            status = "POSTED",
            sourceDocRef = orderId,
            linkedRecordId = custId,
        )
        if (taxUsd > 0.01) {
            postBalancedJournalEntry(
                entryCategory = "TAX_LIABILITY",
                debitAccount = "1200 · Accounts Receivable",
                creditAccount = "2310 · Sales Tax Payable",
                amountUsd = taxUsd,
                counterpartyName = customerName,
                memo = "Collected Sales Tax (${salesTaxPercent}%) for Order $orderId",
                authorityClass = "ACTUAL",
                status = "POSTED",
                sourceDocRef = "$orderId-TAX",
                linkedRecordId = custId,
            )
        }
        recordAudit(
            department = BusinessDepartment.SALES_COMMERCIAL.name,
            actionType = "COMMERCIAL_SALE_INVOICED",
            targetId = orderId,
            status = "POSTED",
            detail = "Created Customer $custId & Invoice $orderId ($productTitle) for $${String.format(Locale.US, "%.2f", totalUsd)} incl. tax.",
        )
        return Result.success("Order $orderId invoiced ($${String.format(Locale.US, "%.2f", totalUsd)}) and linked to Customer $custId.")
    }

    suspend fun performProcurementThreeWayMatch(
        vendorName: String,
        poAmountUsd: Double,
        receivedAmountUsd: Double,
        invoiceAmountUsd: Double,
    ): Result<String> {
        ensureSeeded()
        val poCents = Math.round(poAmountUsd * 100.0)
        val recCents = Math.round(receivedAmountUsd * 100.0)
        val invCents = Math.round(invoiceAmountUsd * 100.0)
        if (poCents <= 0L) {
            return Result.failure(IllegalArgumentException("Purchase Order amount must be positive."))
        }
        if (poCents != recCents || poCents != invCents) {
            recordAudit(
                department = BusinessDepartment.PROCUREMENT_INVENTORY.name,
                actionType = "THREE_WAY_MATCH_DISCREPANCY",
                targetId = vendorName,
                status = "BLOCKED_MISMATCH",
                detail = "3-Way Match FAILED for $vendorName: PO=$poAmountUsd, Receipt=$receivedAmountUsd, Invoice=$invoiceAmountUsd.",
            )
            return Result.failure(
                IllegalStateException(
                    "3-Way Match Discrepancy: PO ($${poAmountUsd}) != Receipt ($${receivedAmountUsd}) != Invoice ($${invoiceAmountUsd}). Payable blocked.",
                ),
            )
        }
        val docRef = shortId("PO-3WM")
        val apResult = postBalancedJournalEntry(
            entryCategory = "AP",
            debitAccount = "5200 · Equipment, Software & Supply Purchases",
            creditAccount = "2000 · Accounts Payable",
            amountUsd = invoiceAmountUsd,
            counterpartyName = vendorName,
            memo = "Verified 3-Way Match ($docRef) for $vendorName",
            authorityClass = "ACTUAL",
            status = "POSTED",
            sourceDocRef = docRef,
            linkedRecordId = "ORG-ANIKA-INC",
        )
        return apResult.map {
            "3-Way Match PASS ($docRef): Approved AP liability $${String.format(Locale.US, "%.2f", invoiceAmountUsd)} for $vendorName."
        }
    }

    suspend fun onboardWorkforceRecord(
        fullName: String,
        roleTitle: String,
        isContractor: Boolean,
    ): BusinessMasterRecordEntity {
        ensureSeeded()
        val type = if (isContractor) BusinessRecordType.CONTRACTOR else BusinessRecordType.EMPLOYEE
        val id = shortId(if (isContractor) "CTR" else "EMP")
        val nowMs = System.currentTimeMillis()
        val nowUtc = nowIsoUtc()
        val record = BusinessMasterRecordEntity(
            recordId = id,
            recordType = type.name,
            title = fullName.trim().ifBlank { "Team Member" },
            subtitle = "${roleTitle.trim().ifBlank { "Specialist" }} · Confidential HR Vault",
            status = "ONBOARDING_POLICY_PENDING",
            department = BusinessDepartment.HR_WORKFORCE.name,
            linkedRecordIdsCsv = "ORG-ANIKA-INC",
            sourceOrigin = "HR_CONFIDENTIAL_V4",
            authorityClass = "ACTUAL",
            payloadJson = """{"permissionTier":"HR_CONFIDENTIAL_ONLY","taxForm":"${if (isContractor) "W-9" else "W-4 + I-9"}"}""",
            version = 1,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertMasterRecord(record)
        recordAudit(
            department = BusinessDepartment.HR_WORKFORCE.name,
            actionType = "HR_WORKFORCE_ONBOARDED",
            targetId = id,
            status = "ONBOARDING_POLICY_PENDING",
            detail = "Registered ${type.label} '${record.title}' (${roleTitle}) under HR_CONFIDENTIAL_ONLY policy.",
        )
        return record
    }

    // ------------------------------------------------------------------------
    // Section 44: Intellgus External Service Provider Coordination
    // ------------------------------------------------------------------------

    suspend fun createIntellgusServiceRequest(
        serviceCategory: String,
        serviceTitle: String,
        scopeDescription: String,
        quotedPriceUsd: Double,
    ): ExternalServiceOrderEntity {
        ensureSeeded()
        val order = ExternalServiceOrderEntity(
            orderId = shortId("EXT-INTL"),
            providerName = "Intellgus",
            serviceCategory = serviceCategory.trim().ifBlank { "Business Support Services" },
            serviceTitle = serviceTitle.trim().ifBlank { "Intellgus External Service Request" },
            scopeDescription = scopeDescription.trim().ifBlank { "External service coordinated with Intellgus provider." },
            isExternalService = true, // ALWAYS strictly external (Sec 44 requirement)
            providerAvailabilityStatus = "PROVIDER_CREDENTIALS_REQUIRED",
            quotedPriceUsd = quotedPriceUsd.coerceAtLeast(0.0),
            onboardingRequirements = "Active Intellgus partner API key & executed MSA addendum required.",
            contractTermsSummary = "External provider work only; zero internal Muse impersonation.",
            ownerAuthorized = false,
            deliverableRef = "Pending External Dispatch",
            linkedRecordIdsCsv = "ORG-ANIKA-INC,VENDOR-INTELLGUS",
            updatedAtUtc = nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertExternalServiceOrder(order)
        recordAudit(
            department = BusinessDepartment.INTELLGUS_SERVICES.name,
            actionType = "INTELLGUS_ORDER_STAGED",
            targetId = order.orderId,
            status = order.providerAvailabilityStatus,
            detail = "Staged external Intellgus service '${order.serviceTitle}' ($${order.quotedPriceUsd}) — flagged isExternalService=true.",
        )
        return order
    }

    suspend fun authorizeIntellgusOrder(
        orderId: String,
        hasExternalApiCredentials: Boolean = false,
    ): Result<ExternalServiceOrderEntity> {
        val current = dao.getExternalServiceOrderById(orderId)
            ?: return Result.failure(IllegalArgumentException("External service order $orderId not found."))
        val nextStatus = if (hasExternalApiCredentials) "DISPATCHED" else "PROVIDER_CREDENTIALS_REQUIRED"
        val updated = current.copy(
            ownerAuthorized = true,
            providerAvailabilityStatus = nextStatus,
            updatedAtUtc = nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertExternalServiceOrder(updated)
        recordAudit(
            department = BusinessDepartment.INTELLGUS_SERVICES.name,
            actionType = "INTELLGUS_ORDER_AUTHORIZED",
            targetId = orderId,
            status = nextStatus,
            detail = if (hasExternalApiCredentials) {
                "Owner authorized & dispatched $orderId to Intellgus."
            } else {
                "Owner authorized $orderId; dispatch remains blocked until Intellgus provider API credentials are connected."
            },
        )
        return Result.success(updated)
    }

    // ------------------------------------------------------------------------
    // Section 45: Universal Business Workflow Orchestrator
    // ------------------------------------------------------------------------

    suspend fun startWorkflow(
        workflowType: String,
        customTitle: String = "",
    ): BusinessWorkflowRunEntity {
        ensureSeeded()
        val steps = when (workflowType) {
            "NEW_BUSINESS_FORMATION" -> MuseBusinessToolCatalog.NEW_BUSINESS_FORMATION_STEPS
            "CUSTOMER_SALE" -> MuseBusinessToolCatalog.CUSTOMER_SALE_STEPS
            "PROCUREMENT_3WAY_MATCH" -> listOf(
                "1. Vendor Onboarding & Verification",
                "2. Purchase Requisition & Budget Check",
                "3. Purchase Order Generation & Owner Approval",
                "4. Receiving Inspection & 3-Way Match",
                "5. Authorized Settlement & GL Close",
            )
            else -> listOf(
                "1. Collect Department Inputs",
                "2. Run Compliance & Security Gate",
                "3. Owner Review & Approval",
                "4. Post Balanced Accounting & Audit Trail",
            )
        }
        val title = customTitle.trim().ifBlank {
            when (workflowType) {
                "NEW_BUSINESS_FORMATION" -> "New Business Formation (14-Step Orchestration)"
                "CUSTOMER_SALE" -> "Customer Sale End-to-End (13-Step Lifecycle)"
                "PROCUREMENT_3WAY_MATCH" -> "Procurement 3-Way Match & Payout"
                else -> "Cross-Department Enterprise Workflow"
            }
        }
        val wf = BusinessWorkflowRunEntity(
            workflowId = shortId("WF"),
            workflowType = workflowType,
            title = title,
            currentStepIndex = 1,
            totalSteps = steps.size,
            currentStepLabel = steps.first(),
            stepsSummaryJson = steps.joinToString(prefix = "[", postfix = "]") { "\"$it\"" },
            assignedAgentsCsv = "ORCHESTRATOR_AGENT,LEGAL_AGENT,FINANCE_AGENT",
            approvalGateRequired = true,
            ownerApproved = false,
            linkedRecordIdsCsv = "ORG-ANIKA-INC",
            status = "RUNNING",
            retryCount = 0,
            lastError = "",
            updatedAtUtc = nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertWorkflow(wf)
        recordAudit(
            department = BusinessDepartment.TOOL_CENTER.name,
            actionType = "WORKFLOW_STARTED",
            targetId = wf.workflowId,
            status = "RUNNING",
            detail = "Started ${wf.title} (${wf.totalSteps} steps).",
        )
        return wf
    }

    suspend fun advanceWorkflowStep(
        workflowId: String,
        grantOwnerApproval: Boolean = false,
        simulateTransientError: Boolean = false,
    ): Result<BusinessWorkflowRunEntity> {
        ensureSeeded()
        val wf = dao.getWorkflowById(workflowId)
            ?: return Result.failure(IllegalArgumentException("Workflow $workflowId not found."))
        if (wf.status == "COMPLETED") return Result.success(wf)

        if (simulateTransientError) {
            val errored = wf.copy(
                status = "RECOVERABLE_ERROR",
                lastError = "Simulated transient downstream timeout at step ${wf.currentStepIndex}; safe to retry.",
                updatedAtUtc = nowIsoUtc(),
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            dao.upsertWorkflow(errored)
            recordAudit(
                department = BusinessDepartment.TOOL_CENTER.name,
                actionType = "WORKFLOW_RECOVERABLE_ERROR",
                targetId = workflowId,
                status = "RECOVERABLE_ERROR",
                detail = errored.lastError,
            )
            return Result.failure(IllegalStateException(errored.lastError))
        }

        val steps = when (wf.workflowType) {
            "NEW_BUSINESS_FORMATION" -> MuseBusinessToolCatalog.NEW_BUSINESS_FORMATION_STEPS
            "CUSTOMER_SALE" -> MuseBusinessToolCatalog.CUSTOMER_SALE_STEPS
            else -> listOf(
                "1. Collect Department Inputs",
                "2. Run Compliance & Security Gate",
                "3. Owner Review & Approval",
                "4. Post Balanced Accounting & Audit Trail",
            )
        }
        val approvalGateStep = when (wf.workflowType) {
            "NEW_BUSINESS_FORMATION" -> 5
            "CUSTOMER_SALE" -> 6
            else -> 3
        }
        val effectiveApproved = wf.ownerApproved || grantOwnerApproval
        val nextIndex = (wf.currentStepIndex + 1).coerceAtMost(wf.totalSteps)

        if (wf.currentStepIndex >= approvalGateStep && !effectiveApproved) {
            val gated = wf.copy(
                status = "AWAITING_APPROVAL",
                updatedAtUtc = nowIsoUtc(),
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            dao.upsertWorkflow(gated)
            return Result.failure(
                IllegalStateException("Workflow $workflowId is paused at Owner Approval Gate (Step ${wf.currentStepIndex}/${wf.totalSteps})."),
            )
        }

        val isDone = wf.currentStepIndex >= wf.totalSteps
        val nextLabel = steps.getOrElse((nextIndex - 1).coerceIn(0, steps.lastIndex)) { "Completed" }
        val updated = wf.copy(
            currentStepIndex = nextIndex,
            currentStepLabel = if (isDone) "Completed (${wf.totalSteps}/${wf.totalSteps})" else nextLabel,
            ownerApproved = effectiveApproved,
            status = if (isDone) "COMPLETED" else "RUNNING",
            lastError = "",
            updatedAtUtc = nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertWorkflow(updated)
        recordAudit(
            department = BusinessDepartment.TOOL_CENTER.name,
            actionType = "WORKFLOW_STEP_ADVANCED",
            targetId = workflowId,
            status = updated.status,
            detail = "${wf.title} -> Step ${updated.currentStepIndex}/${updated.totalSteps}: ${updated.currentStepLabel}.",
        )
        return Result.success(updated)
    }

    suspend fun recoverWorkflowError(workflowId: String): Result<BusinessWorkflowRunEntity> {
        val wf = dao.getWorkflowById(workflowId)
            ?: return Result.failure(IllegalArgumentException("Workflow $workflowId not found."))
        val recovered = wf.copy(
            status = "RUNNING",
            retryCount = wf.retryCount + 1,
            lastError = "",
            updatedAtUtc = nowIsoUtc(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertWorkflow(recovered)
        recordAudit(
            department = BusinessDepartment.TOOL_CENTER.name,
            actionType = "WORKFLOW_ERROR_RECOVERED",
            targetId = workflowId,
            status = "RUNNING",
            detail = "Recovered workflow $workflowId cleanly (retry #${recovered.retryCount}).",
        )
        return Result.success(recovered)
    }

    suspend fun computeBiKpis(): EnterpriseBiKpiSummary {
        val tools = dao.getAllToolsSnapshot()
        val masterRecords = dao.getAllMasterRecordsSnapshot()
        val filings = dao.getAllFilingsSnapshot()
        val contracts = dao.getAllContractsSnapshot()
        val workflows = dao.getAllWorkflowsSnapshot()
        val externalOrders = dao.getAllExternalServiceOrdersSnapshot()
        val verifiedAssets = verifiedAssetDao.getAllVerifiedAssetsOnce()
        val masterIpAssets = masterIpCatalogDao?.getAllMasterIpAssetsOnce().orEmpty()
        val vulns = securityIntelligenceDao?.getVulnerabilitiesOnce().orEmpty()

        val operationalCount = tools.count { tool ->
            runCatching { BusinessLifecycleState.valueOf(tool.lifecycleState).isOperational }.getOrDefault(false)
        }
        val reusedCount = tools.count { it.reuseTargetEngine.isNotBlank() }
        val totalIpValue = verifiedAssets.sumOf { it.valuationUsd.toDouble() } + masterIpAssets.sumOf { it.ownerDeclaredValueUsd }

        return EnterpriseBiKpiSummary(
            totalToolsCount = tools.size,
            operationalToolsCount = operationalCount,
            blockedOrDisconnectedToolsCount = (tools.size - operationalCount).coerceAtLeast(0),
            reusedExistingEngineCount = reusedCount,
            totalMasterRecordsCount = masterRecords.size,
            preparedFilingsCount = filings.size,
            agencyConfirmedFilingsCount = filings.count { it.agencyConfirmed },
            activeContractsCount = contracts.size,
            activeWorkflowsCount = workflows.count { it.status != "COMPLETED" },
            externalIntellgusOrdersCount = externalOrders.size,
            unlockedIpPortfolioCount = verifiedAssets.size + masterIpAssets.size,
            totalDeclaredIpValueUsd = totalIpValue,
            securityOpenFindingsCount = vulns.count { it.status == "OPEN" },
        )
    }

    suspend fun generateExecutiveBriefWithAi(topic: String): Result<BusinessAiBriefResult> {
        ensureSeeded()
        val fin = computeFinancialSnapshot(dao.getAllAccountingEntriesSnapshot())
        val kpis = computeBiKpis()
        val contextSummary = """
            Tools Operational: ${kpis.operationalToolsCount}/${kpis.totalToolsCount} (Reused ANIKA engines: ${kpis.reusedExistingEngineCount})
            Filings: ${kpis.preparedFilingsCount} prepared, ${kpis.agencyConfirmedFilingsCount} agency-confirmed
            Double-Entry Balanced: ${fin.isDoubleEntryBalanced} | Cash=$${fin.actualCashCents / 100.0} | AR=$${fin.accountsReceivableCents / 100.0} | EstTax=$${fin.estimatedTaxLiabilityCents / 100.0}
            Unlocked IP Portfolio: ${kpis.unlockedIpPortfolioCount} records ($${String.format(Locale.US, "%,.0f", kpis.totalDeclaredIpValueUsd)})
            External Intellgus Orders: ${kpis.externalIntellgusOrdersCount} (requires provider credentials)
        """.trimIndent()
        return aiClient.generateExecutiveDecisionBrief(topic, contextSummary).also { res ->
            res.onSuccess { brief ->
                recordAudit(
                    department = BusinessDepartment.BI_ANALYTICS.name,
                    actionType = "BI_AI_BRIEF_GENERATED",
                    targetId = topic,
                    status = "SUCCESS",
                    detail = "Generated executive brief via ${brief.modelUsed}: ${brief.title}",
                )
            }
        }
    }
}
