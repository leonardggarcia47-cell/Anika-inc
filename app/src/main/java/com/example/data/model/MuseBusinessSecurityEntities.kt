package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RbacRoleCategory(
    val displayName: String,
    val summary: String,
) {
    OWNER_CONTROLLER(
        "Owner / Primary Controller",
        "Full system authority including audited emergency override",
    ),
    CORPORATE_OFFICER(
        "Corporate Officer / Director",
        "Broad administrative rights within legal, formation, and financial governance",
    ),
    DEPARTMENT_LEAD(
        "Department Lead",
        "Full control inside assigned department tools and records; limited cross-dept visibility",
    ),
    OPERATOR_SPECIALIST(
        "Operator / Specialist",
        "Execute specific department tools under approval workflows",
    ),
    AGENT(
        "AI Agent",
        "Fine-grained tool-specific permissions; cannot hold Owner or standing payment authority",
    ),
    EXTERNAL_PROVIDER_LIAISON(
        "External Provider Liaison",
        "Scoped, time-limited access to external request/response channels only",
    ),
    AUDITOR_READ_ONLY(
        "Auditor / Read-Only",
        "View and export rights only with zero write or execute capability",
    ),
    SERVICE_ACCOUNT(
        "Service Account",
        "Tightly scoped, rotated machine identity for automated workflows",
    ),
}

enum class RbacToolLevel {
    EXECUTE,
    CONFIGURE,
    INSTALL,
    RETIRE,
}

enum class RbacAction(val isHighRisk: Boolean) {
    READ(false),
    CREATE(false),
    UPDATE(false),
    DELETE(true),
    APPROVE(true),
    SUBMIT(true),
    INITIATE_PAYMENT(true),
    SIGN(true),
    ROTATE_SECRET(true),
    MASS_EXPORT(true),
    EMERGENCY_OVERRIDE(true),
}

enum class SecuritySensitivityLevel(val rank: Int, val label: String) {
    PUBLIC(1, "Public"),
    INTERNAL(2, "Internal"),
    CONFIDENTIAL(3, "Confidential"),
    RESTRICTED_OWNER_ONLY(4, "Restricted (Owner Only)"),
}

enum class HighRiskGateType(
    val label: String,
    val requiresMfa: Boolean,
    val requiresDualControlDefault: Boolean,
    val ownerOnly: Boolean,
    val policySummary: String,
) {
    PAYMENT_INITIATION(
        label = "Payment Initiation / Transfer",
        requiresMfa = true,
        requiresDualControlDefault = true,
        ownerOnly = false,
        policySummary = "Explicit authorization + MFA + dual control above threshold; connected bank account != payment authority.",
    ),
    AGENCY_FILING_SUBMISSION(
        label = "Agency / Gov Filing Submission",
        requiresMfa = true,
        requiresDualControlDefault = false,
        ownerOnly = false,
        policySummary = "Owner or designated corporate officer approval + credential vault check; preparer != submitter.",
    ),
    CONTRACT_SIGNATURE(
        label = "Contract Signature / Amendment",
        requiresMfa = true,
        requiresDualControlDefault = false,
        ownerOnly = false,
        policySummary = "Authorized signatory + cryptographic SHA-256 digital signature verification.",
    ),
    SECRET_ROTATION_REVEAL(
        label = "Secret / Credential Rotation or Reveal",
        requiresMfa = true,
        requiresDualControlDefault = true,
        ownerOnly = false,
        policySummary = "Dual authorization required + immutable full audit logging.",
    ),
    MASS_EXPORT_DLP_OVERRIDE(
        label = "Mass Data Export / DLP Override",
        requiresMfa = true,
        requiresDualControlDefault = false,
        ownerOnly = true,
        policySummary = "Owner approval + explicit justification logging required.",
    ),
    AGENT_PRIVILEGE_ELEVATION(
        label = "Agent Privilege Elevation",
        requiresMfa = true,
        requiresDualControlDefault = false,
        ownerOnly = true,
        policySummary = "Temporary, time-bound, fully audited elevation; never Owner or standing financial authority.",
    ),
    EMERGENCY_OVERRIDE(
        label = "Emergency Override",
        requiresMfa = true,
        requiresDualControlDefault = false,
        ownerOnly = true,
        policySummary = "Owner only + immediate Security Incident Event + mandatory post-incident review.",
    ),
}

enum class IncidentSeverity(val rank: Int, val label: String) {
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High"),
    CRITICAL(4, "Critical"),
}

enum class IncidentLifecycleStage(val stepOrder: Int, val label: String) {
    DETECTION(1, "1. Detection"),
    TRIAGE(2, "2. Triage & Classification"),
    CONTAINMENT(3, "3. Containment"),
    INVESTIGATION(4, "4. Investigation"),
    ERADICATION_RECOVERY(5, "5. Eradication & Recovery"),
    POST_INCIDENT(6, "6. Post-Incident Review");

    fun next(): IncidentLifecycleStage? {
        val idx = entries.indexOf(this)
        return if (idx + 1 < entries.size) entries[idx + 1] else null
    }
}

enum class SecurityCadenceFrequency(val label: String) {
    CONTINUOUS("Continuous"),
    DAILY_WEEKLY("Daily / Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    ON_EVENT("On Event"),
}

@Entity(tableName = "biz_rbac_policies")
data class EnterpriseRbacPolicyEntity(
    @PrimaryKey val principalId: String,
    val principalName: String,
    val roleCategory: String, // RbacRoleCategory.name
    val departmentScope: String, // "ALL" or BusinessDepartment.name
    val allowedToolLevelsCsv: String, // EXECUTE,CONFIGURE,INSTALL,RETIRE
    val allowedRecordTypesCsv: String, // ALL or BusinessRecordType CSV
    val allowedActionsCsv: String, // RbacAction CSV
    val allowedToolIdsCsv: String, // Specific toolIds for Agents or "*"
    val jurisdictionScope: String, // "ALL" or "US-WA,US-DE,US-FED"
    val amountThresholdUsd: Double, // Max single-op threshold before dual-control / block
    val sensitivityCeiling: String, // SecuritySensitivityLevel.name
    val isStandingPrivilegeAllowed: Boolean, // Must be false for high-risk actions
    val lastAccessReviewUtc: String,
    val accessReviewStatus: String, // CERTIFIED, DUE_FOR_REVIEW, REVOKED
    val expiresAtEpochMs: Long, // 0L = no expiry (non-liaison); >0 = time-bound
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "biz_security_gates")
data class SecurityAuthorizationGateEntity(
    @PrimaryKey val gateId: String,
    val gateType: String, // HighRiskGateType.name
    val targetRecordId: String,
    val department: String,
    val requestedByActor: String,
    val requestedActionSummary: String,
    val amountUsd: Double,
    val requiresMfa: Boolean,
    val mfaVerified: Boolean,
    val requiresDualControl: Boolean,
    val firstApproverActor: String,
    val secondApproverActor: String,
    val justificationNote: String,
    val credentialVaultChecked: Boolean,
    val status: String, // PENDING_GATE, AUTHORIZED, REJECTED, EXPIRED
    val expiresAtEpochMs: Long,
    val linkedWorkflowId: String,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "biz_security_incidents_v4")
data class SecurityIncidentV4Entity(
    @PrimaryKey val incidentId: String,
    val title: String,
    val severity: String, // IncidentSeverity.name
    val stage: String, // IncidentLifecycleStage.name
    val detectionSource: String, // SECURITY_EVENT_MONITOR, SESSION_MONITOR, DLP_GUARD, AUDIT_LOG_ANALYZER, TOOL_HEALTH_MONITOR, EMERGENCY_OVERRIDE
    val summary: String,
    val containmentActionsCsv: String, // SESSION_TERMINATED,PERMISSION_FROZEN,CREDENTIAL_REVOKED,NETWORK_ISOLATED
    val investigationTimelineJson: String,
    val linkedRecordIdsCsv: String,
    val recoveryVerified: Boolean,
    val lessonsLearned: String,
    val accessReviewTriggered: Boolean,
    val status: String, // OPEN, CONTAINED, RECOVERED, CLOSED
    val detectedAtUtc: String,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "biz_continuity_plans")
data class ContinuityRecoveryPlanEntity(
    @PrimaryKey val planId: String,
    val planCategory: String, // BACKUP_POLICY, DR_RUNBOOK, BCP_SCENARIO
    val title: String,
    val criticalityTier: String, // CRITICAL, OPERATIONAL, ARCHIVAL
    val targetSystemOrDept: String,
    val rtoMinutes: Int,
    val rpoMinutes: Int,
    val retentionPolicy: String,
    val backupChecksumSha256: String,
    val lastValidatedUtc: String,
    val restoreTestPassed: Boolean,
    val permissionsVerified: Boolean,
    val secretsVerified: Boolean,
    val auditTrailVerified: Boolean,
    val operationalToolsVerified: Boolean,
    val recoveryVerificationStatus: String, // UNVERIFIED, VERIFIED_READY, DEGRADED
    val ownerRunbookNotes: String,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)
