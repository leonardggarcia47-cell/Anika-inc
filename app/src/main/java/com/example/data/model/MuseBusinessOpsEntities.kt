package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class BusinessDepartment(
    val sectionNumber: Int,
    val displayName: String,
    val shortCode: String,
    val expectedToolCount: Int,
) {
    TOOL_CENTER(30, "Universal Business Tool Center", "TOOLS", 15),
    FORMATION_CORPORATE(31, "Business Formation & Corporate Services", "CORP", 23),
    LEGAL_CONTRACTS(32, "Legal & Contract Management", "LEGAL", 30),
    GOV_REGULATORY(33, "Government Agency & Regulatory", "GOV", 25),
    ACCOUNTING(34, "Accounting & Bookkeeping", "ACCT", 30),
    BANKING_PAYMENTS(35, "Banking & Payment Integration", "BANK", 25),
    TAX_ADMIN(36, "Tax Administration", "TAX", 23),
    SALES_COMMERCIAL(37, "Sales, Customer & Revenue", "SALES", 25),
    PROCUREMENT_INVENTORY(38, "Procurement, Inventory & Supply", "PROC", 20),
    HR_WORKFORCE(39, "Human Resources & Workforce", "HR", 22),
    PROJECT_DEV(40, "Project, Product & Development", "DEV", 25),
    COMMS_DOCS(41, "Communication & Document Automation", "DOCS", 20),
    BI_ANALYTICS(42, "Business Intelligence & Analytics", "BI", 20),
    SECURITY_CONTINUITY(43, "Business Security & Continuity", "SEC", 20),
    INTELLGUS_SERVICES(44, "Intellgus Service Integration", "INTL", 20),
}

enum class BusinessLifecycleState(val label: String, val isOperational: Boolean) {
    ALREADY_IMPLEMENTED("Already Implemented", true),
    AVAILABLE_FOR_REUSE("Available for Reuse", true),
    INSTALLED_UNCONFIGURED("Installed (Unconfigured)", false),
    CONFIGURED_DISCONNECTED("Configured (Disconnected)", false),
    CONNECTED_UNTESTED("Connected (Untested)", false),
    TESTED_OPERATIONAL("Tested & Operational", true),
    BLOCKED_CREDENTIALS("Blocked: Credentials Required", false),
    BLOCKED_PROVIDER("Blocked: External Provider Needed", false),
    AWAITING_AUTHORIZATION("Awaiting Owner Authorization", false),
    REQUIRES_DEVELOPMENT("Requires Development", false),
}

enum class ToolLifecycleStage(val stepIndex: Int, val label: String) {
    DISCOVER(1, "1. Discover"),
    INSPECT_EXISTING(2, "2. Inspect Existing Capabilities"),
    REGISTER(3, "3. Register"),
    INSTALL(4, "4. Install"),
    CONFIGURE(5, "5. Configure"),
    CONNECT(6, "6. Connect"),
    TEST(7, "7. Test"),
    AUTHORIZE(8, "8. Authorize"),
    ACTIVATE(9, "9. Activate"),
    MONITOR(10, "10. Monitor"),
    MAINTAIN(11, "11. Maintain");

    fun next(): ToolLifecycleStage? {
        val entriesList = entries
        val idx = entriesList.indexOf(this)
        return if (idx + 1 < entriesList.size) entriesList[idx + 1] else null
    }
}

enum class BusinessRecordType(val label: String) {
    ORGANIZATION("Organization"),
    DEPARTMENT("Department"),
    PERSON("Person"),
    CUSTOMER("Customer"),
    VENDOR("Vendor"),
    EMPLOYEE("Employee"),
    CONTRACTOR("Contractor"),
    PRODUCT("Product"),
    SERVICE("Service"),
    ASSET("Asset"),
    INTELLECTUAL_PROPERTY("Intellectual Property"),
    DOCUMENT("Document"),
    AGENCY("Government Agency"),
    PROJECT("Project"),
    TASK("Task"),
    AGENT("Agent"),
    APPROVAL("Approval"),
}

enum class ContractLifecycleStage(val stepOrder: Int, val label: String) {
    DRAFT(1, "Draft"),
    REVIEW(2, "Review"),
    NEGOTIATE(3, "Negotiate"),
    APPROVE(4, "Approve"),
    SIGN(5, "Sign"),
    EXECUTE(6, "Execute"),
    MONITOR(7, "Monitor"),
    RENEW_OR_TERMINATE(8, "Renew / Terminate"),
    ARCHIVE(9, "Archive");

    fun next(): ContractLifecycleStage? {
        val idx = entries.indexOf(this)
        return if (idx + 1 < entries.size) entries[idx + 1] else null
    }
}

enum class CommercialPipelineStage(val stepOrder: Int, val label: String) {
    LEAD(1, "Lead"),
    CUSTOMER(2, "Customer"),
    PROPOSAL(3, "Proposal"),
    QUOTE(4, "Quote"),
    AGREEMENT(5, "Agreement"),
    ORDER(6, "Order"),
    INVOICE(7, "Invoice"),
    PAYMENT(8, "Payment"),
    DELIVERY(9, "Delivery"),
    SUPPORT(10, "Support"),
    RENEWAL(11, "Renewal");

    fun next(): CommercialPipelineStage? {
        val idx = entries.indexOf(this)
        return if (idx + 1 < entries.size) entries[idx + 1] else null
    }
}

enum class BusinessHubSection(val label: String) {
    OVERVIEW_BI("Overview & BI (42/48)"),
    TOOL_CENTER("Tool Center (30/47)"),
    FORMATION_LEGAL_GOV("Formation, Legal & Gov (31–33)"),
    FINANCE_BANK_TAX("Accounting, Bank & Tax (34–36)"),
    SALES_PROCUREMENT_HR("Sales, Supply & HR (37–39)"),
    DEV_COMMS_SEC_INTELLGUS("Dev, Docs, Sec & Intellgus (40–44)"),
    SECURITY_GOVERNANCE("Security, RBAC & Continuity (43)"),
    WORKFLOWS_DATA("Workflows & Records (45–46)"),
}

@Entity(tableName = "biz_tools")
data class BusinessToolRegistryEntity(
    @PrimaryKey val toolId: String,
    val sectionNumber: Int,
    val toolOrderInSection: Int,
    val department: String,
    val name: String,
    val description: String,
    val inputSchemaJson: String,
    val outputSchemaJson: String,
    val requiredPermission: String,
    val dependenciesCsv: String,
    val integrationMethod: String,
    val reuseTargetEngine: String,
    val lifecycleStage: String,
    val lifecycleState: String,
    val installed: Boolean,
    val configured: Boolean,
    val connected: Boolean,
    val tested: Boolean,
    val authorized: Boolean,
    val lastTestResult: String,
    val executionCount: Int,
    val lastExecutedUtc: String,
    val lastOutputSummary: String,
    val version: String,
    val versionHistoryJson: String,
    val ownerMaintainer: String,
    val operationalStatus: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "biz_master_records")
data class BusinessMasterRecordEntity(
    @PrimaryKey val recordId: String,
    val recordType: String,
    val title: String,
    val subtitle: String,
    val status: String,
    val department: String,
    val linkedRecordIdsCsv: String,
    val sourceOrigin: String,
    val authorityClass: String, // ACTUAL, ESTIMATED, PROJECTED, PREPARED
    val payloadJson: String,
    val version: Int,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "biz_formation_filings")
data class CorporateFormationFilingEntity(
    @PrimaryKey val filingId: String,
    val domainCategory: String, // FORMATION (31) or REGULATORY (33)
    val entityName: String,
    val entityStructure: String, // LLC, C-CORP, SOLE_PROP, S-CORP
    val jurisdiction: String,
    val agencyName: String,
    val agencyUrl: String,
    val filingType: String,
    val submissionMethod: String,
    val authRequirement: String,
    val apiOrPortalStatus: String, // LOCAL_PREPARED, EXTERNAL_PORTAL_ONLY, API_UNCONFIGURED, SUBMITTED_AWAITING_AGENCY, OFFICIALLY_CONFIRMED, REJECTED_NEEDS_CORRECTION
    val filingFeeUsd: Double,
    val deadlineUtc: String,
    val documentPrepared: Boolean,
    val ownerReviewed: Boolean,
    val ownerApproved: Boolean,
    val submittedExternal: Boolean,
    val agencyConfirmed: Boolean,
    val evidenceRef: String,
    val rejectionOrCorrectionNote: String,
    val linkedRecordIdsCsv: String,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "biz_contracts")
data class BusinessContractEntity(
    @PrimaryKey val contractId: String,
    val contractType: String,
    val title: String,
    val counterpartyName: String,
    val counterpartyVerified: Boolean,
    val effectiveDateUtc: String,
    val expirationDateUtc: String,
    val valueUsd: Double,
    val paymentTerms: String,
    val clausesSummary: String,
    val obligationsCsv: String,
    val riskScore: Int, // 0..100 (higher = higher risk)
    val riskNotes: String,
    val lifecycleStage: String, // DRAFT..ARCHIVE
    val ownerApproved: Boolean,
    val eSignatureProviderStatus: String, // LOCAL_SIGNED_DIGEST, EXTERNAL_ESIGN_CREDENTIALS_REQUIRED
    val signedDigestSha256: String,
    val amendmentCount: Int,
    val linkedRecordIdsCsv: String,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "biz_accounting_entries")
data class AccountingLedgerTransactionEntity(
    @PrimaryKey val entryId: String,
    val entryCategory: String, // JOURNAL, AP, AR, INVOICE, PAYMENT, BANK_MATCH, TAX_ESTIMATE, TAX_PAYMENT, PO
    val debitAccount: String,
    val creditAccount: String,
    val amountCents: Long,
    val authorityClass: String, // ACTUAL, ESTIMATED, PROJECTED
    val status: String, // PREPARED, PENDING_AUTH, SUBMITTED, POSTED, SETTLED, RECONCILED, REJECTED
    val bankPermissionTier: String, // INTERNAL_LEDGER, READ_ONLY_TELEMETRY, OWNER_WALLET_GATED, EXTERNAL_CREDENTIALS_REQUIRED
    val isBankReconciled: Boolean,
    val counterpartyName: String,
    val dueDateUtc: String,
    val periodLabel: String,
    val sourceDocRef: String,
    val linkedRecordId: String,
    val memo: String,
    val timestampUtc: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "biz_workflow_runs")
data class BusinessWorkflowRunEntity(
    @PrimaryKey val workflowId: String,
    val workflowType: String, // NEW_BUSINESS_FORMATION, CUSTOMER_SALE, MONTH_END_CLOSE, PROCUREMENT_3WAY_MATCH, CUSTOM
    val title: String,
    val currentStepIndex: Int,
    val totalSteps: Int,
    val currentStepLabel: String,
    val stepsSummaryJson: String,
    val assignedAgentsCsv: String,
    val approvalGateRequired: Boolean,
    val ownerApproved: Boolean,
    val linkedRecordIdsCsv: String,
    val status: String, // RUNNING, AWAITING_APPROVAL, RECOVERABLE_ERROR, COMPLETED
    val retryCount: Int,
    val lastError: String,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "biz_external_service_orders")
data class ExternalServiceOrderEntity(
    @PrimaryKey val orderId: String,
    val providerName: String, // "Intellgus", "Stripe", "DocuSign", etc.
    val serviceCategory: String,
    val serviceTitle: String,
    val scopeDescription: String,
    val isExternalService: Boolean, // Always true for external providers (Sec 44 requirement)
    val providerAvailabilityStatus: String, // PROVIDER_CREDENTIALS_REQUIRED, CONTRACT_PENDING, QUOTE_STAGED, DISPATCHED, DELIVERED
    val quotedPriceUsd: Double,
    val onboardingRequirements: String,
    val contractTermsSummary: String,
    val ownerAuthorized: Boolean,
    val deliverableRef: String,
    val linkedRecordIdsCsv: String,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "biz_audit_events")
data class BusinessOpsAuditEntity(
    @PrimaryKey val auditId: String,
    val correlationId: String,
    val department: String,
    val actor: String,
    val actionType: String,
    val targetId: String,
    val status: String,
    val detail: String,
    val sourceOrigin: String,
    val timestampUtc: String,
    val epochMs: Long,
)
