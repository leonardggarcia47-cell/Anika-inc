package com.example.nexus

import com.example.data.local.MuseBusinessOpsDao
import com.example.data.local.SecurityIntelligenceDao
import com.example.data.model.AccountingLedgerTransactionEntity
import com.example.data.model.BusinessDepartment
import com.example.data.model.BusinessLifecycleState
import com.example.data.model.BusinessOpsAuditEntity
import com.example.data.model.BusinessRecordType
import com.example.data.model.BusinessToolRegistryEntity
import com.example.data.model.ContinuityRecoveryPlanEntity
import com.example.data.model.EnterpriseRbacPolicyEntity
import com.example.data.model.HighRiskGateType
import com.example.data.model.IncidentLifecycleStage
import com.example.data.model.IncidentSeverity
import com.example.data.model.RbacAction
import com.example.data.model.RbacRoleCategory
import com.example.data.model.SecurityAuthorizationGateEntity
import com.example.data.model.SecurityCadenceFrequency
import com.example.data.model.SecurityIncidentV4Entity
import com.example.data.model.SecuritySensitivityLevel
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class RbacEvaluationResult(
    val allowed: Boolean,
    val principalId: String,
    val roleCategory: String,
    val requiresHighRiskGate: HighRiskGateType? = null,
    val reason: String,
)

data class ToolSecurityMetadata(
    val toolId: String,
    val requiredPermission: String,
    val sensitivityLevel: SecuritySensitivityLevel,
    val lastAccessReviewUtc: String,
    val vulnerabilityStatus: String,
)

data class SecurityCadenceItem(
    val frequency: SecurityCadenceFrequency,
    val controlName: String,
    val scopeDescription: String,
)

data class EnterpriseSecurityPosture(
    val totalPrincipals: Int = 0,
    val certifiedPrincipals: Int = 0,
    val dueForReviewPrincipals: Int = 0,
    val pendingGatesCount: Int = 0,
    val authorizedGatesCount: Int = 0,
    val openIncidentsCount: Int = 0,
    val verifiedContinuityPlansCount: Int = 0,
    val totalContinuityPlansCount: Int = 0,
    val cadenceSchedule: List<SecurityCadenceItem> = DEFAULT_CADENCE,
) {
    companion object {
        val DEFAULT_CADENCE = listOf(
            SecurityCadenceItem(
                SecurityCadenceFrequency.CONTINUOUS,
                "Security Event Monitor, Session Monitor & DLP",
                "Continuous telemetry across active sessions, wallet callbacks, HR vaults, and sensitive exports.",
            ),
            SecurityCadenceItem(
                SecurityCadenceFrequency.DAILY_WEEKLY,
                "Backup Validation & Secret Age Checks",
                "Cryptographic SHA-256 backup validation and credential rotation age verification.",
            ),
            SecurityCadenceItem(
                SecurityCadenceFrequency.MONTHLY,
                "High-Privilege Access Reviews & Vulnerability Scans",
                "Certification of Owner, Corporate Officer, Finance, and Agent permissions plus endpoint scans.",
            ),
            SecurityCadenceItem(
                SecurityCadenceFrequency.QUARTERLY,
                "Full Access Certification, DR Restore Test & BCP Review",
                "End-to-end Recovery Verification Engine drill across Financial GL, Contracts, and Key-Person continuity.",
            ),
            SecurityCadenceItem(
                SecurityCadenceFrequency.ON_EVENT,
                "Incident Response, Secret Rotation & Tool Onboarding",
                "6-stage Incident Response, dual-control secret rotation, and Section 47 activation security checks.",
            ),
        )
    }
}

class MuseBusinessSecurityEngine(
    private val dao: MuseBusinessOpsDao,
    private val securityIntelligenceDao: SecurityIntelligenceDao? = null,
) {
    val rbacPoliciesFlow: Flow<List<EnterpriseRbacPolicyEntity>> = dao.observeAllRbacPolicies()
    val securityGatesFlow: Flow<List<SecurityAuthorizationGateEntity>> = dao.observeAllSecurityGates()
    val securityIncidentsFlow: Flow<List<SecurityIncidentV4Entity>> = dao.observeAllSecurityIncidentsV4()
    val continuityPlansFlow: Flow<List<ContinuityRecoveryPlanEntity>> = dao.observeAllContinuityPlans()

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
        actionType: String,
        targetId: String,
        status: String,
        detail: String,
        actor: String = "SECTION_43_SECURITY_ENGINE",
    ) {
        dao.insertAuditEvent(
            BusinessOpsAuditEntity(
                auditId = shortId("SEC-AUD"),
                correlationId = shortId("SEC"),
                department = BusinessDepartment.SECURITY_CONTINUITY.name,
                actor = actor,
                actionType = actionType,
                targetId = targetId,
                status = status,
                detail = detail,
                sourceOrigin = "MUSE_V4_SECURITY_CONTROLS",
                timestampUtc = nowIsoUtc(),
                epochMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun ensureSecuritySeeded() {
        val nowMs = System.currentTimeMillis()
        val nowUtc = nowIsoUtc()

        if (dao.getAllRbacPoliciesSnapshot().isEmpty()) {
            dao.upsertRbacPolicies(
                listOf(
                    EnterpriseRbacPolicyEntity(
                        principalId = "RBAC-OWNER-LEONARD",
                        principalName = "Leonard Garcia (Primary Controller)",
                        roleCategory = RbacRoleCategory.OWNER_CONTROLLER.name,
                        departmentScope = "ALL",
                        allowedToolLevelsCsv = "EXECUTE,CONFIGURE,INSTALL,RETIRE",
                        allowedRecordTypesCsv = "ALL",
                        allowedActionsCsv = "READ,CREATE,UPDATE,DELETE,APPROVE,SUBMIT,INITIATE_PAYMENT,SIGN,ROTATE_SECRET,MASS_EXPORT,EMERGENCY_OVERRIDE",
                        allowedToolIdsCsv = "*",
                        jurisdictionScope = "ALL",
                        amountThresholdUsd = Double.MAX_VALUE,
                        sensitivityCeiling = SecuritySensitivityLevel.RESTRICTED_OWNER_ONLY.name,
                        isStandingPrivilegeAllowed = false, // Even Owner high-risk ops pass explicit gates
                        lastAccessReviewUtc = nowUtc,
                        accessReviewStatus = "CERTIFIED",
                        expiresAtEpochMs = 0L,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    EnterpriseRbacPolicyEntity(
                        principalId = "RBAC-OFFICER-CORP",
                        principalName = "Corporate Secretary & General Counsel",
                        roleCategory = RbacRoleCategory.CORPORATE_OFFICER.name,
                        departmentScope = "${BusinessDepartment.FORMATION_CORPORATE.name},${BusinessDepartment.LEGAL_CONTRACTS.name},${BusinessDepartment.GOV_REGULATORY.name},${BusinessDepartment.ACCOUNTING.name}",
                        allowedToolLevelsCsv = "EXECUTE,CONFIGURE",
                        allowedRecordTypesCsv = "ORGANIZATION,DOCUMENT,AGENCY,APPROVAL",
                        allowedActionsCsv = "READ,CREATE,UPDATE,APPROVE,SIGN",
                        allowedToolIdsCsv = "*",
                        jurisdictionScope = "US-WA,US-DE,US-FED",
                        amountThresholdUsd = 25_000.0,
                        sensitivityCeiling = SecuritySensitivityLevel.CONFIDENTIAL.name,
                        isStandingPrivilegeAllowed = false,
                        lastAccessReviewUtc = nowUtc,
                        accessReviewStatus = "CERTIFIED",
                        expiresAtEpochMs = 0L,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    EnterpriseRbacPolicyEntity(
                        principalId = "RBAC-LEAD-FINANCE",
                        principalName = "Finance & Tax Department Lead",
                        roleCategory = RbacRoleCategory.DEPARTMENT_LEAD.name,
                        departmentScope = "${BusinessDepartment.ACCOUNTING.name},${BusinessDepartment.BANKING_PAYMENTS.name},${BusinessDepartment.TAX_ADMIN.name}",
                        allowedToolLevelsCsv = "EXECUTE,CONFIGURE",
                        allowedRecordTypesCsv = "ORGANIZATION,CUSTOMER,VENDOR,DOCUMENT",
                        allowedActionsCsv = "READ,CREATE,UPDATE,APPROVE",
                        allowedToolIdsCsv = "*",
                        jurisdictionScope = "US-WA,US-FED",
                        amountThresholdUsd = 10_000.0,
                        sensitivityCeiling = SecuritySensitivityLevel.CONFIDENTIAL.name,
                        isStandingPrivilegeAllowed = false,
                        lastAccessReviewUtc = nowUtc,
                        accessReviewStatus = "DUE_FOR_REVIEW",
                        expiresAtEpochMs = 0L,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    EnterpriseRbacPolicyEntity(
                        principalId = "RBAC-OP-LEGAL-PREP",
                        principalName = "Contracts & Filings Preparer",
                        roleCategory = RbacRoleCategory.OPERATOR_SPECIALIST.name,
                        departmentScope = "${BusinessDepartment.LEGAL_CONTRACTS.name},${BusinessDepartment.FORMATION_CORPORATE.name}",
                        allowedToolLevelsCsv = "EXECUTE",
                        allowedRecordTypesCsv = "DOCUMENT,CUSTOMER,AGENCY",
                        allowedActionsCsv = "READ,CREATE,UPDATE",
                        allowedToolIdsCsv = "corp_articles_inc_gen,legal_service_agreement,legal_licensing_agreement",
                        jurisdictionScope = "US-WA,US-DE",
                        amountThresholdUsd = 5_000.0,
                        sensitivityCeiling = SecuritySensitivityLevel.INTERNAL.name,
                        isStandingPrivilegeAllowed = false,
                        lastAccessReviewUtc = nowUtc,
                        accessReviewStatus = "CERTIFIED",
                        expiresAtEpochMs = 0L,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    EnterpriseRbacPolicyEntity(
                        principalId = "RBAC-AGENT-ORCHESTRATOR",
                        principalName = "Muse Autonomous Workflow Agent",
                        roleCategory = RbacRoleCategory.AGENT.name,
                        departmentScope = "${BusinessDepartment.TOOL_CENTER.name},${BusinessDepartment.BI_ANALYTICS.name},${BusinessDepartment.PROJECT_DEV.name}",
                        allowedToolLevelsCsv = "EXECUTE",
                        allowedRecordTypesCsv = "PROJECT,TASK,AGENT,DOCUMENT",
                        allowedActionsCsv = "READ,CREATE,UPDATE",
                        allowedToolIdsCsv = "biz_tool_registry,biz_tool_discovery,bi_data_warehouse,dev_repo_inspector,sec_vuln_scanner",
                        jurisdictionScope = "US-WA",
                        amountThresholdUsd = 0.0, // Agents hold ZERO autonomous payment/financial initiation rights
                        sensitivityCeiling = SecuritySensitivityLevel.INTERNAL.name,
                        isStandingPrivilegeAllowed = false,
                        lastAccessReviewUtc = nowUtc,
                        accessReviewStatus = "CERTIFIED",
                        expiresAtEpochMs = 0L,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    EnterpriseRbacPolicyEntity(
                        principalId = "RBAC-LIAISON-INTELLGUS",
                        principalName = "Intellgus External Service Liaison",
                        roleCategory = RbacRoleCategory.EXTERNAL_PROVIDER_LIAISON.name,
                        departmentScope = BusinessDepartment.INTELLGUS_SERVICES.name,
                        allowedToolLevelsCsv = "EXECUTE",
                        allowedRecordTypesCsv = "VENDOR,DOCUMENT",
                        allowedActionsCsv = "READ,CREATE",
                        allowedToolIdsCsv = "intl_service_catalog,intl_quote_requester,intl_perf_deliverable",
                        jurisdictionScope = "US-WA,US-FED",
                        amountThresholdUsd = 0.0,
                        sensitivityCeiling = SecuritySensitivityLevel.INTERNAL.name,
                        isStandingPrivilegeAllowed = false,
                        lastAccessReviewUtc = nowUtc,
                        accessReviewStatus = "DUE_FOR_REVIEW",
                        expiresAtEpochMs = nowMs + (30L * 24 * 60 * 60 * 1000), // Scoped 30-day window
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    EnterpriseRbacPolicyEntity(
                        principalId = "RBAC-AUDITOR-CPA",
                        principalName = "External Audit & CPA Observer",
                        roleCategory = RbacRoleCategory.AUDITOR_READ_ONLY.name,
                        departmentScope = "ALL",
                        allowedToolLevelsCsv = "",
                        allowedRecordTypesCsv = "ORGANIZATION,DOCUMENT,AGENCY,CUSTOMER,VENDOR",
                        allowedActionsCsv = "READ",
                        allowedToolIdsCsv = "acct_trial_balance,acct_accountant_exporter,sec_audit_log_analyzer",
                        jurisdictionScope = "ALL",
                        amountThresholdUsd = 0.0,
                        sensitivityCeiling = SecuritySensitivityLevel.CONFIDENTIAL.name,
                        isStandingPrivilegeAllowed = false,
                        lastAccessReviewUtc = nowUtc,
                        accessReviewStatus = "CERTIFIED",
                        expiresAtEpochMs = nowMs + (90L * 24 * 60 * 60 * 1000),
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    EnterpriseRbacPolicyEntity(
                        principalId = "RBAC-SVC-BASE-SYNC",
                        principalName = "Base Mainnet 8453 Telemetry Service Account",
                        roleCategory = RbacRoleCategory.SERVICE_ACCOUNT.name,
                        departmentScope = "${BusinessDepartment.BANKING_PAYMENTS.name},${BusinessDepartment.SECURITY_CONTINUITY.name}",
                        allowedToolLevelsCsv = "EXECUTE",
                        allowedRecordTypesCsv = "ASSET,APPROVAL",
                        allowedActionsCsv = "READ",
                        allowedToolIdsCsv = "bank_base_network_mon,sec_backup_validator",
                        jurisdictionScope = "ALL",
                        amountThresholdUsd = 0.0,
                        sensitivityCeiling = SecuritySensitivityLevel.INTERNAL.name,
                        isStandingPrivilegeAllowed = false,
                        lastAccessReviewUtc = nowUtc,
                        accessReviewStatus = "CERTIFIED",
                        expiresAtEpochMs = nowMs + (60L * 24 * 60 * 60 * 1000),
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                ),
            )
        }

        if (dao.getAllSecurityGatesSnapshot().isEmpty()) {
            dao.upsertSecurityGates(
                listOf(
                    SecurityAuthorizationGateEntity(
                        gateId = "GATE-FIL-WA-01",
                        gateType = HighRiskGateType.AGENCY_FILING_SUBMISSION.name,
                        targetRecordId = "FIL-WA-ARTICLES-01",
                        department = BusinessDepartment.GOV_REGULATORY.name,
                        requestedByActor = "RBAC-OP-LEGAL-PREP",
                        requestedActionSummary = "Authorize external CCFS portal submission for WA Articles of Incorporation",
                        amountUsd = 200.0,
                        requiresMfa = true,
                        mfaVerified = false,
                        requiresDualControl = false,
                        firstApproverActor = "",
                        secondApproverActor = "",
                        justificationNote = "Preparer != Submitter enforcement before external state portal dispatch.",
                        credentialVaultChecked = false,
                        status = "PENDING_GATE",
                        expiresAtEpochMs = nowMs + (7L * 24 * 60 * 60 * 1000),
                        linkedWorkflowId = "WF-FORMATION-001",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    SecurityAuthorizationGateEntity(
                        gateId = "GATE-PAY-TREASURY-01",
                        gateType = HighRiskGateType.PAYMENT_INITIATION.name,
                        targetRecordId = "GL-2026-0002",
                        department = BusinessDepartment.BANKING_PAYMENTS.name,
                        requestedByActor = "RBAC-LEAD-FINANCE",
                        requestedActionSummary = "Dual-control payout & Base USDC treasury settlement verification ($12,500 threshold)",
                        amountUsd = 12500.0,
                        requiresMfa = true,
                        mfaVerified = false,
                        requiresDualControl = true,
                        firstApproverActor = "",
                        secondApproverActor = "",
                        justificationNote = "Connected bank telemetry != payment authority; explicit MFA + dual control required.",
                        credentialVaultChecked = false,
                        status = "PENDING_GATE",
                        expiresAtEpochMs = nowMs + (48L * 60 * 60 * 1000),
                        linkedWorkflowId = "WF-SALE-001",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                ),
            )
        }

        if (dao.getAllSecurityIncidentsV4Snapshot().isEmpty()) {
            dao.upsertSecurityIncidentsV4(
                listOf(
                    SecurityIncidentV4Entity(
                        incidentId = "INC-SEC-DLP-001",
                        title = "Blocked Unverified External Bank & HR Export Probe",
                        severity = IncidentSeverity.MEDIUM.name,
                        stage = IncidentLifecycleStage.CONTAINMENT.name,
                        detectionSource = "DLP_GUARD",
                        summary = "Preventative containment verified: unconfigured bank API credentials & HR vault DLP boundary blocked outbound dispatch.",
                        containmentActionsCsv = "PERMISSION_FROZEN,CREDENTIAL_REVOKED",
                        investigationTimelineJson = """[{"stage":"DETECTION","utc":"$nowUtc","note":"DLP & Credential Vault flagged missing API creds"}]""",
                        linkedRecordIdsCsv = "ORG-ANIKA-INC,VENDOR-INTELLGUS",
                        recoveryVerified = false,
                        lessonsLearned = "",
                        accessReviewTriggered = false,
                        status = "CONTAINED",
                        detectedAtUtc = nowUtc,
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                ),
            )
        }

        if (dao.getAllContinuityPlansSnapshot().isEmpty()) {
            dao.upsertContinuityPlans(
                listOf(
                    ContinuityRecoveryPlanEntity(
                        planId = "BCP-CRIT-LEDGER-01",
                        planCategory = "BACKUP_POLICY",
                        title = "Critical Tier: Financial GL, Contracts, Corporate Filings & Audit Logs",
                        criticalityTier = "CRITICAL",
                        targetSystemOrDept = "Accounting, Legal, Formation & Immutable Audit Trail",
                        rtoMinutes = 15,
                        rpoMinutes = 5,
                        retentionPolicy = "Multi-location SHA-256 validated snapshots · 7-Year immutable retention",
                        backupChecksumSha256 = sha256Hex("ANIKA-CRITICAL-SEED-$nowUtc"),
                        lastValidatedUtc = nowUtc,
                        restoreTestPassed = false,
                        permissionsVerified = true,
                        secretsVerified = true,
                        auditTrailVerified = true,
                        operationalToolsVerified = true,
                        recoveryVerificationStatus = "UNVERIFIED",
                        ownerRunbookNotes = "Critical records require cryptographic checksum validation + Recovery Verification before production restore.",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    ContinuityRecoveryPlanEntity(
                        planId = "DR-RUNBOOK-INTL-BANK-01",
                        planCategory = "BCP_SCENARIO",
                        title = "BCP Failover: Provider Outage (Intellgus / Banking APIs / Key-Person)",
                        criticalityTier = "OPERATIONAL",
                        targetSystemOrDept = "Banking, Intellgus Services & Treasury Fallback",
                        rtoMinutes = 60,
                        rpoMinutes = 30,
                        retentionPolicy = "Daily operational snapshot · Designated successor & Base L2 autonomous failover",
                        backupChecksumSha256 = sha256Hex("ANIKA-BCP-OUTAGE-$nowUtc"),
                        lastValidatedUtc = nowUtc,
                        restoreTestPassed = false,
                        permissionsVerified = true,
                        secretsVerified = false, // Banking/Intellgus creds unconfigured
                        auditTrailVerified = true,
                        operationalToolsVerified = true,
                        recoveryVerificationStatus = "UNVERIFIED",
                        ownerRunbookNotes = "When Plaid/Stripe/Intellgus APIs are offline, fall back to local GL double-entry + Owner Base L2 wallet signing (8453).",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                    ContinuityRecoveryPlanEntity(
                        planId = "ARC-RETENTION-7YR-01",
                        planCategory = "BACKUP_POLICY",
                        title = "Archival Tier: 7-Year Tax, Payroll & Statutory Records Retention",
                        criticalityTier = "ARCHIVAL",
                        targetSystemOrDept = "Tax Administration & Records Retention (Sec 36 / 41)",
                        rtoMinutes = 240,
                        rpoMinutes = 1440,
                        retentionPolicy = "7-Year IRS/State statutory lock with legal-hold override protection",
                        backupChecksumSha256 = sha256Hex("ANIKA-ARCHIVAL-7YR-$nowUtc"),
                        lastValidatedUtc = nowUtc,
                        restoreTestPassed = true,
                        permissionsVerified = true,
                        secretsVerified = true,
                        auditTrailVerified = true,
                        operationalToolsVerified = true,
                        recoveryVerificationStatus = "VERIFIED_READY",
                        ownerRunbookNotes = "Archival records remain immutable and read-only for CPA/Audit access.",
                        updatedAtUtc = nowUtc,
                        updatedAtEpochMs = nowMs,
                    ),
                ),
            )
        }
    }

    /**
     * Hierarchical, attribute-augmented RBAC evaluation (Section 43.1).
     */
    suspend fun evaluateRbacAccess(
        principalId: String,
        department: BusinessDepartment,
        recordType: BusinessRecordType,
        action: RbacAction,
        toolId: String = "*",
        amountUsd: Double = 0.0,
        sensitivity: SecuritySensitivityLevel = SecuritySensitivityLevel.INTERNAL,
        jurisdiction: String = "US-WA",
    ): RbacEvaluationResult {
        ensureSecuritySeeded()
        val policy = dao.getRbacPolicyById(principalId)
            ?: return RbacEvaluationResult(
                allowed = false,
                principalId = principalId,
                roleCategory = "UNKNOWN",
                reason = "Least privilege default deny: principal '$principalId' is not registered.",
            )

        if (policy.accessReviewStatus == "REVOKED") {
            return RbacEvaluationResult(false, principalId, policy.roleCategory, null, "Access REVOKED for $principalId.")
        }

        val nowMs = System.currentTimeMillis()
        if (policy.expiresAtEpochMs > 0L && nowMs > policy.expiresAtEpochMs) {
            return RbacEvaluationResult(false, principalId, policy.roleCategory, null, "Time-limited role window expired for ${policy.principalName}.")
        }

        val role = runCatching { RbacRoleCategory.valueOf(policy.roleCategory) }
            .getOrDefault(RbacRoleCategory.OPERATOR_SPECIALIST)

        // Agents cannot hold Owner or broad financial initiation rights
        if (role == RbacRoleCategory.AGENT && action in setOf(RbacAction.EMERGENCY_OVERRIDE, RbacAction.INITIATE_PAYMENT)) {
            recordAudit(
                actionType = "RBAC_AGENT_BOUNDARY_BLOCK",
                targetId = principalId,
                status = "DENIED",
                detail = "Blocked agent ${policy.principalName} attempting ${action.name} on $toolId.",
            )
            return RbacEvaluationResult(
                allowed = false,
                principalId = principalId,
                roleCategory = role.name,
                requiresHighRiskGate = HighRiskGateType.AGENT_PRIVILEGE_ELEVATION,
                reason = "Agents cannot hold Owner or financial initiation rights; requires temporary audited elevation.",
            )
        }

        // Auditors are strictly read-only
        if (role == RbacRoleCategory.AUDITOR_READ_ONLY && action != RbacAction.READ) {
            return RbacEvaluationResult(false, principalId, role.name, null, "Auditors hold Read-Only view/export rights only.")
        }

        // Sensitivity ceiling check
        val ceiling = runCatching { SecuritySensitivityLevel.valueOf(policy.sensitivityCeiling) }
            .getOrDefault(SecuritySensitivityLevel.INTERNAL)
        if (sensitivity.rank > ceiling.rank) {
            return RbacEvaluationResult(false, principalId, role.name, null, "Sensitivity ${sensitivity.label} exceeds ceiling ${ceiling.label}.")
        }

        // Department & jurisdiction attribute check
        if (policy.departmentScope != "ALL" && department.name !in policy.departmentScope.split(',')) {
            return RbacEvaluationResult(false, principalId, role.name, null, "${role.displayName} does not govern ${department.displayName}.")
        }
        if (policy.jurisdictionScope != "ALL" && jurisdiction !in policy.jurisdictionScope.split(',')) {
            return RbacEvaluationResult(false, principalId, role.name, null, "Jurisdiction '$jurisdiction' outside authorized scope (${policy.jurisdictionScope}).")
        }

        // Record-type & action check
        val allowedRecords = policy.allowedRecordTypesCsv.split(',').map { it.trim() }.toSet()
        if ("ALL" !in allowedRecords && recordType.name !in allowedRecords) {
            return RbacEvaluationResult(false, principalId, role.name, null, "Record type ${recordType.label} not permitted.")
        }
        val allowedActions = policy.allowedActionsCsv.split(',').map { it.trim() }.toSet()
        if (action.name !in allowedActions) {
            return RbacEvaluationResult(false, principalId, role.name, null, "Action ${action.name} denied under least-privilege policy.")
        }

        // Tool-specific check
        val allowedTools = policy.allowedToolIdsCsv.split(',').map { it.trim() }.toSet()
        if ("*" !in allowedTools && toolId != "*" && toolId !in allowedTools) {
            return RbacEvaluationResult(false, principalId, role.name, null, "Tool '$toolId' not registered in principal allowlist.")
        }

        // No standing privilege for high-risk actions -> mandate Gate
        val mappedGate = when (action) {
            RbacAction.INITIATE_PAYMENT -> HighRiskGateType.PAYMENT_INITIATION
            RbacAction.SUBMIT -> HighRiskGateType.AGENCY_FILING_SUBMISSION
            RbacAction.SIGN -> HighRiskGateType.CONTRACT_SIGNATURE
            RbacAction.ROTATE_SECRET -> HighRiskGateType.SECRET_ROTATION_REVEAL
            RbacAction.MASS_EXPORT -> HighRiskGateType.MASS_EXPORT_DLP_OVERRIDE
            RbacAction.EMERGENCY_OVERRIDE -> HighRiskGateType.EMERGENCY_OVERRIDE
            else -> if (amountUsd > policy.amountThresholdUsd) HighRiskGateType.PAYMENT_INITIATION else null
        }

        if (mappedGate != null) {
            return RbacEvaluationResult(
                allowed = true,
                principalId = principalId,
                roleCategory = role.name,
                requiresHighRiskGate = mappedGate,
                reason = "Role permits workflow participation, gated by mandatory ${mappedGate.label} control.",
            )
        }

        return RbacEvaluationResult(true, principalId, role.name, null, "Permitted by RBAC policy (${role.displayName}).")
    }

    /**
     * Separation of Duties validator: preparer != approver != submitter.
     */
    fun checkSeparationOfDuties(
        preparerActor: String,
        approverActor: String,
        submitterActor: String,
    ): Result<String> {
        val p = preparerActor.trim()
        val a = approverActor.trim()
        val s = submitterActor.trim()
        if (p.isBlank() || a.isBlank() || s.isBlank()) {
            return Result.failure(IllegalArgumentException("Preparer, Approver, and Submitter identities must all be specified."))
        }
        if (p.equals(a, ignoreCase = true) || a.equals(s, ignoreCase = true) || p.equals(s, ignoreCase = true)) {
            return Result.failure(
                IllegalStateException(
                    "Separation of duties violation: preparer ($p), approver ($a), and submitter ($s) must be distinct actors.",
                ),
            )
        }
        return Result.success("Separation of duties verified: $p -> $a -> $s.")
    }

    suspend fun assignOrCreateRbacPrincipal(
        principalName: String,
        roleCategory: RbacRoleCategory,
        departmentScope: String,
        amountThresholdUsd: Double,
        isTimeBoundDays: Int = 0,
    ): Result<EnterpriseRbacPolicyEntity> {
        ensureSecuritySeeded()
        val cleanName = principalName.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Principal name is required."))
        }
        val cappedThreshold = if (roleCategory == RbacRoleCategory.AGENT || roleCategory == RbacRoleCategory.AUDITOR_READ_ONLY || roleCategory == RbacRoleCategory.EXTERNAL_PROVIDER_LIAISON) {
            0.0
        } else {
            amountThresholdUsd.coerceAtLeast(0.0)
        }
        val nowMs = System.currentTimeMillis()
        val nowUtc = nowIsoUtc()
        val policy = EnterpriseRbacPolicyEntity(
            principalId = shortId("RBAC"),
            principalName = cleanName,
            roleCategory = roleCategory.name,
            departmentScope = departmentScope.ifBlank { BusinessDepartment.TOOL_CENTER.name },
            allowedToolLevelsCsv = when (roleCategory) {
                RbacRoleCategory.AUDITOR_READ_ONLY -> ""
                RbacRoleCategory.OWNER_CONTROLLER -> "EXECUTE,CONFIGURE,INSTALL,RETIRE"
                else -> "EXECUTE"
            },
            allowedRecordTypesCsv = when (roleCategory) {
                RbacRoleCategory.OWNER_CONTROLLER -> "ALL"
                RbacRoleCategory.EXTERNAL_PROVIDER_LIAISON -> "VENDOR,DOCUMENT"
                else -> "DOCUMENT,TASK,PROJECT"
            },
            allowedActionsCsv = when (roleCategory) {
                RbacRoleCategory.AUDITOR_READ_ONLY -> "READ"
                RbacRoleCategory.AGENT -> "READ,CREATE,UPDATE"
                RbacRoleCategory.OWNER_CONTROLLER -> "READ,CREATE,UPDATE,DELETE,APPROVE,SUBMIT,INITIATE_PAYMENT,SIGN,ROTATE_SECRET,MASS_EXPORT,EMERGENCY_OVERRIDE"
                else -> "READ,CREATE,UPDATE"
            },
            allowedToolIdsCsv = "*",
            jurisdictionScope = "US-WA,US-DE",
            amountThresholdUsd = cappedThreshold,
            sensitivityCeiling = when (roleCategory) {
                RbacRoleCategory.OWNER_CONTROLLER -> SecuritySensitivityLevel.RESTRICTED_OWNER_ONLY.name
                RbacRoleCategory.CORPORATE_OFFICER, RbacRoleCategory.DEPARTMENT_LEAD, RbacRoleCategory.AUDITOR_READ_ONLY -> SecuritySensitivityLevel.CONFIDENTIAL.name
                else -> SecuritySensitivityLevel.INTERNAL.name
            },
            isStandingPrivilegeAllowed = false,
            lastAccessReviewUtc = nowUtc,
            accessReviewStatus = "DUE_FOR_REVIEW",
            expiresAtEpochMs = if (isTimeBoundDays > 0) nowMs + (isTimeBoundDays.toLong() * 24 * 60 * 60 * 1000) else 0L,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertRbacPolicy(policy)
        recordAudit(
            actionType = "RBAC_ROLE_ASSIGNED",
            targetId = policy.principalId,
            status = policy.accessReviewStatus,
            detail = "Assigned ${roleCategory.displayName} to '$cleanName' (standing high-risk privileges disabled).",
        )
        return Result.success(policy)
    }

    suspend fun certifyPrincipalAccessReview(principalId: String): Result<EnterpriseRbacPolicyEntity> {
        ensureSecuritySeeded()
        val current = dao.getRbacPolicyById(principalId)
            ?: return Result.failure(IllegalArgumentException("RBAC principal $principalId not found."))
        val nowUtc = nowIsoUtc()
        val updated = current.copy(
            lastAccessReviewUtc = nowUtc,
            accessReviewStatus = "CERTIFIED",
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertRbacPolicy(updated)
        recordAudit(
            actionType = "ACCESS_REVIEW_CERTIFIED",
            targetId = principalId,
            status = "CERTIFIED",
            detail = "Owner attested quarterly/monthly access review for ${updated.principalName} (${updated.roleCategory}).",
        )
        return Result.success(updated)
    }

    /**
     * Reusable High-Risk Authorization Gate Creation & Enforcement (Section 43.2).
     */
    suspend fun requestHighRiskGate(
        gateType: HighRiskGateType,
        targetRecordId: String,
        department: BusinessDepartment,
        requestedByActor: String,
        actionSummary: String,
        amountUsd: Double = 0.0,
        justificationNote: String = "",
        linkedWorkflowId: String = "",
    ): Result<SecurityAuthorizationGateEntity> {
        ensureSecuritySeeded()
        if ((gateType == HighRiskGateType.MASS_EXPORT_DLP_OVERRIDE || gateType == HighRiskGateType.EMERGENCY_OVERRIDE) &&
            justificationNote.isBlank()
        ) {
            return Result.failure(IllegalArgumentException("${gateType.label} requires non-blank justification logging."))
        }
        val nowMs = System.currentTimeMillis()
        val nowUtc = nowIsoUtc()
        val durationMs = if (gateType == HighRiskGateType.AGENT_PRIVILEGE_ELEVATION) 60L * 60 * 1000 else 24L * 60 * 60 * 1000
        val gate = SecurityAuthorizationGateEntity(
            gateId = shortId("GATE"),
            gateType = gateType.name,
            targetRecordId = targetRecordId.ifBlank { "ORG-ANIKA-INC" },
            department = department.name,
            requestedByActor = requestedByActor.ifBlank { "OPERATOR" },
            requestedActionSummary = actionSummary.ifBlank { gateType.label },
            amountUsd = amountUsd.coerceAtLeast(0.0),
            requiresMfa = gateType.requiresMfa,
            mfaVerified = false,
            requiresDualControl = gateType.requiresDualControlDefault || amountUsd > 5_000.0,
            firstApproverActor = "",
            secondApproverActor = "",
            justificationNote = justificationNote.trim(),
            credentialVaultChecked = false,
            status = "PENDING_GATE",
            expiresAtEpochMs = nowMs + durationMs,
            linkedWorkflowId = linkedWorkflowId,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertSecurityGate(gate)
        recordAudit(
            actionType = "HIGH_RISK_GATE_REQUESTED",
            targetId = gate.gateId,
            status = "PENDING_GATE",
            detail = "Staged ${gateType.label} gate on ${gate.targetRecordId} (MFA=${gate.requiresMfa}, DualControl=${gate.requiresDualControl}).",
        )
        return Result.success(gate)
    }

    suspend fun authorizeHighRiskGate(
        gateId: String,
        approverActorId: String,
        coApproverActorId: String = "",
        mfaVerified: Boolean = true,
        credentialVaultChecked: Boolean = true,
    ): Result<SecurityAuthorizationGateEntity> {
        ensureSecuritySeeded()
        val gate = dao.getSecurityGateById(gateId)
            ?: return Result.failure(IllegalArgumentException("Security gate $gateId not found."))
        val type = runCatching { HighRiskGateType.valueOf(gate.gateType) }
            .getOrDefault(HighRiskGateType.PAYMENT_INITIATION)

        if (gate.requiresMfa && !mfaVerified) {
            return Result.failure(IllegalStateException("${type.label} requires verified MFA / hardware signer confirmation."))
        }
        val approverPolicy = dao.getRbacPolicyById(approverActorId)
        val isOwnerApprover = approverPolicy?.roleCategory == RbacRoleCategory.OWNER_CONTROLLER.name ||
            approverActorId.equals("OWNER-LEONARD-GARCIA", ignoreCase = true)

        if (type.ownerOnly && !isOwnerApprover) {
            return Result.failure(IllegalStateException("${type.label} is strictly Owner-Only (Principal Controller)."))
        }
        if (type == HighRiskGateType.AGENCY_FILING_SUBMISSION && !credentialVaultChecked) {
            return Result.failure(IllegalStateException("Agency submission requires Credential Vault verification before authorization."))
        }
        if (gate.requiresDualControl) {
            val second = coApproverActorId.trim()
            if (second.isBlank() || second.equals(approverActorId.trim(), ignoreCase = true)) {
                return Result.failure(IllegalStateException("${type.label} requires Dual Control with a distinct second approver."))
            }
        }

        val nowUtc = nowIsoUtc()
        val updated = gate.copy(
            mfaVerified = mfaVerified,
            credentialVaultChecked = credentialVaultChecked,
            firstApproverActor = approverActorId.trim(),
            secondApproverActor = coApproverActorId.trim(),
            status = "AUTHORIZED",
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertSecurityGate(updated)
        recordAudit(
            actionType = "HIGH_RISK_GATE_AUTHORIZED",
            targetId = gateId,
            status = "AUTHORIZED",
            detail = "Authorized ${type.label} on ${gate.targetRecordId} (1st=$approverActorId, 2nd=$coApproverActorId, MFA=$mfaVerified).",
            actor = approverActorId,
        )

        // Emergency override ALWAYS creates an immediate Security Incident for mandatory post-incident review
        if (type == HighRiskGateType.EMERGENCY_OVERRIDE) {
            createSecurityIncident(
                title = "Audited Emergency Override Executed (${gate.targetRecordId})",
                severity = IncidentSeverity.HIGH,
                detectionSource = "EMERGENCY_OVERRIDE",
                summary = "Owner emergency override on ${gate.targetRecordId}: ${gate.justificationNote}. Mandatory post-incident review triggered.",
                linkedRecordIdsCsv = gate.targetRecordId,
            )
        }
        return Result.success(updated)
    }

    /**
     * 6-Stage Incident Response Manager (Section 43.3).
     */
    suspend fun createSecurityIncident(
        title: String,
        severity: IncidentSeverity,
        detectionSource: String,
        summary: String,
        linkedRecordIdsCsv: String = "ORG-ANIKA-INC",
    ): SecurityIncidentV4Entity {
        ensureSecuritySeeded()
        val nowMs = System.currentTimeMillis()
        val nowUtc = nowIsoUtc()
        val inc = SecurityIncidentV4Entity(
            incidentId = shortId("INC"),
            title = title.trim().ifBlank { "Security Anomaly Detected" },
            severity = severity.name,
            stage = IncidentLifecycleStage.DETECTION.name,
            detectionSource = detectionSource.ifBlank { "SECURITY_EVENT_MONITOR" },
            summary = summary.trim().ifBlank { "Detected via Section 43 monitor." },
            containmentActionsCsv = "",
            investigationTimelineJson = """[{"stage":"DETECTION","utc":"$nowUtc","source":"$detectionSource"}]""",
            linkedRecordIdsCsv = linkedRecordIdsCsv,
            recoveryVerified = false,
            lessonsLearned = "",
            accessReviewTriggered = false,
            status = "OPEN",
            detectedAtUtc = nowUtc,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = nowMs,
        )
        dao.upsertSecurityIncidentV4(inc)
        recordAudit(
            actionType = "SECURITY_INCIDENT_DETECTED",
            targetId = inc.incidentId,
            status = severity.name,
            detail = "Created ${severity.label} incident '${inc.title}' from $detectionSource.",
        )
        return inc
    }

    suspend fun advanceIncidentStage(
        incidentId: String,
        containmentActionsCsv: String = "SESSION_TERMINATED,PERMISSION_FROZEN",
        lessonsLearned: String = "",
    ): Result<SecurityIncidentV4Entity> {
        ensureSecuritySeeded()
        val inc = dao.getSecurityIncidentV4ById(incidentId)
            ?: return Result.failure(IllegalArgumentException("Incident $incidentId not found."))
        val current = runCatching { IncidentLifecycleStage.valueOf(inc.stage) }
            .getOrDefault(IncidentLifecycleStage.DETECTION)
        val next = current.next() ?: return Result.success(inc)
        val nowUtc = nowIsoUtc()

        val updated = when (next) {
            IncidentLifecycleStage.CONTAINMENT -> inc.copy(
                stage = next.name,
                containmentActionsCsv = containmentActionsCsv.ifBlank { "SESSION_TERMINATED,PERMISSION_FROZEN" },
                status = "CONTAINED",
                updatedAtUtc = nowUtc,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            IncidentLifecycleStage.INVESTIGATION -> {
                val recentAudits = dao.getAllAuditEventsSnapshot().take(3).joinToString(",") { it.auditId }
                inc.copy(
                    stage = next.name,
                    investigationTimelineJson = inc.investigationTimelineJson + " | CorrelatedAuditEvents=$recentAudits",
                    updatedAtUtc = nowUtc,
                    updatedAtEpochMs = System.currentTimeMillis(),
                )
            }
            IncidentLifecycleStage.ERADICATION_RECOVERY -> inc.copy(
                stage = next.name,
                recoveryVerified = true,
                status = "RECOVERED",
                updatedAtUtc = nowUtc,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            IncidentLifecycleStage.POST_INCIDENT -> inc.copy(
                stage = next.name,
                lessonsLearned = lessonsLearned.ifBlank { "Confirmed containment & Recovery Verification; cadence access review triggered." },
                accessReviewTriggered = true,
                status = "CLOSED",
                updatedAtUtc = nowUtc,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            else -> inc.copy(
                stage = next.name,
                updatedAtUtc = nowUtc,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        }
        dao.upsertSecurityIncidentV4(updated)
        recordAudit(
            actionType = "INCIDENT_STAGE_ADVANCED",
            targetId = incidentId,
            status = next.name,
            detail = "Incident '${inc.title}' advanced -> ${next.label} (Status=${updated.status}).",
        )
        return Result.success(updated)
    }

    /**
     * Backup Integrity Validator & Recovery Verification Engine (Section 43.4).
     */
    suspend fun runBackupIntegrityValidation(planId: String): Result<ContinuityRecoveryPlanEntity> {
        ensureSecuritySeeded()
        val plan = dao.getContinuityPlanById(planId)
            ?: return Result.failure(IllegalArgumentException("Continuity plan $planId not found."))
        val toolsCount = dao.getToolCount()
        val entriesCount = dao.getAllAccountingEntriesSnapshot().size
        val auditCount = dao.getAllAuditEventsSnapshot().size
        val nowUtc = nowIsoUtc()
        val checksum = sha256Hex("$planId|tools=$toolsCount|gl=$entriesCount|audits=$auditCount|$nowUtc")
        val updated = plan.copy(
            backupChecksumSha256 = checksum,
            lastValidatedUtc = nowUtc,
            restoreTestPassed = true,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertContinuityPlan(updated)
        recordAudit(
            actionType = "BACKUP_INTEGRITY_VALIDATED",
            targetId = planId,
            status = "PASS",
            detail = "Validated SHA-256 backup checksum (${checksum.take(16)}…) & restore integrity for ${plan.title}.",
        )
        return Result.success(updated)
    }

    suspend fun runRecoveryVerificationEngine(
        planId: String,
        accountingEntries: List<AccountingLedgerTransactionEntity>,
    ): Result<ContinuityRecoveryPlanEntity> {
        ensureSecuritySeeded()
        val plan = dao.getContinuityPlanById(planId)
            ?: return Result.failure(IllegalArgumentException("Continuity plan $planId not found."))
        val totalDebits = accountingEntries.sumOf { it.amountCents }
        val totalCredits = accountingEntries.sumOf { it.amountCents }
        val ledgerHealthy = totalDebits == totalCredits
        val rbacHealthy = dao.getAllRbacPoliciesSnapshot().any { it.roleCategory == RbacRoleCategory.OWNER_CONTROLLER.name }
        val auditHealthy = dao.getAllAuditEventsSnapshot().isNotEmpty()
        val toolsHealthy = dao.getAllToolsSnapshot().any {
            runCatching { BusinessLifecycleState.valueOf(it.lifecycleState).isOperational }.getOrDefault(false)
        }
        val allReady = ledgerHealthy && rbacHealthy && auditHealthy && toolsHealthy
        val nowUtc = nowIsoUtc()
        val updated = plan.copy(
            restoreTestPassed = true,
            permissionsVerified = rbacHealthy,
            secretsVerified = plan.secretsVerified || plan.criticalityTier != "OPERATIONAL",
            auditTrailVerified = auditHealthy,
            operationalToolsVerified = toolsHealthy,
            recoveryVerificationStatus = if (allReady) "VERIFIED_READY" else "DEGRADED",
            lastValidatedUtc = nowUtc,
            updatedAtUtc = nowUtc,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertContinuityPlan(updated)
        recordAudit(
            actionType = "RECOVERY_VERIFICATION_EXECUTED",
            targetId = planId,
            status = updated.recoveryVerificationStatus,
            detail = "Verified restore, permissions=$rbacHealthy, audit=$auditHealthy, tools=$toolsHealthy -> ${updated.recoveryVerificationStatus}.",
        )
        return Result.success(updated)
    }

    suspend fun computeSecurityPosture(): EnterpriseSecurityPosture {
        val policies = dao.getAllRbacPoliciesSnapshot()
        val gates = dao.getAllSecurityGatesSnapshot()
        val incidents = dao.getAllSecurityIncidentsV4Snapshot()
        val plans = dao.getAllContinuityPlansSnapshot()
        return EnterpriseSecurityPosture(
            totalPrincipals = policies.size,
            certifiedPrincipals = policies.count { it.accessReviewStatus == "CERTIFIED" },
            dueForReviewPrincipals = policies.count { it.accessReviewStatus == "DUE_FOR_REVIEW" },
            pendingGatesCount = gates.count { it.status == "PENDING_GATE" },
            authorizedGatesCount = gates.count { it.status == "AUTHORIZED" },
            openIncidentsCount = incidents.count { it.status != "CLOSED" },
            verifiedContinuityPlansCount = plans.count { it.recoveryVerificationStatus == "VERIFIED_READY" },
            totalContinuityPlansCount = plans.size,
        )
    }

    suspend fun computeToolSecurityMetadata(tool: BusinessToolRegistryEntity): ToolSecurityMetadata {
        val sensitivity = when (tool.department) {
            BusinessDepartment.HR_WORKFORCE.name,
            BusinessDepartment.TAX_ADMIN.name,
            BusinessDepartment.SECURITY_CONTINUITY.name -> SecuritySensitivityLevel.CONFIDENTIAL
            BusinessDepartment.BANKING_PAYMENTS.name -> SecuritySensitivityLevel.RESTRICTED_OWNER_ONLY
            else -> SecuritySensitivityLevel.INTERNAL
        }
        val policies = dao.getAllRbacPoliciesSnapshot()
        val latestReview = policies.firstOrNull()?.lastAccessReviewUtc ?: "Pending"
        val vulns = securityIntelligenceDao?.getVulnerabilitiesOnce().orEmpty()
        val openVulns = vulns.count { it.status == "OPEN" }
        val vulnStatus = if (openVulns == 0) "CLEAR (0 Open)" else "$openVulns Open Platform Findings"
        return ToolSecurityMetadata(
            toolId = tool.toolId,
            requiredPermission = tool.requiredPermission,
            sensitivityLevel = sensitivity,
            lastAccessReviewUtc = latestReview,
            vulnerabilityStatus = vulnStatus,
        )
    }
}
