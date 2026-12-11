package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class EngineeringCycleStage(val step: Int, val code: String, val label: String) {
    DISCOVER(1, "DISCOVER", "1. Discover"),
    DESIGN(2, "DESIGN", "2. Design"),
    BUILD(3, "BUILD", "3. Build"),
    COMPILE(4, "COMPILE", "4. Compile"),
    TEST(5, "TEST", "5. Test"),
    AUDIT(6, "AUDIT", "6. Audit"),
    SIMULATE(7, "SIMULATE", "7. Simulate"),
    DEPLOY(8, "DEPLOY", "8. Deploy (Wallet Gate)"),
    VERIFY(9, "VERIFY", "9. Verify Receipt"),
    REGISTER(10, "REGISTER", "10. Register"),
    MONITOR(11, "MONITOR", "11. Monitor"),
    IMPROVE(12, "IMPROVE", "12. Improve");

    companion object {
        fun fromCode(code: String): EngineeringCycleStage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DISCOVER
    }
}

enum class AiDevCenterSection(val label: String, val shortBadge: String) {
    AGENT_WORKSPACE("Agent Dev Workspace", "7 AGENTS"),
    SOURCE_EXPLORER("Source Code Explorer", "FILES"),
    AI_CODE_GENERATOR("AI Code Generator", "GEMINI"),
    BUILD_AND_REPO("App Build & Repo", "31 TOOLS"),
    CONTRACT_FACTORY("Smart Contract Factory", "SOLIDITY"),
    CONTRACT_TESTING_LAB("Contract Testing Lab", "11 GATES"),
    BASE_DEPLOY_CENTER("Base Deployment Center", "BASE 8453"),
    ASSET_BROADCAST_ENGINE("Asset Broadcasting", "IP MINT"),
    TOOL_FACTORY_REGISTRY("Developer Tool Registry", "FACTORY"),
    AGENT_TASK_MANAGER("Agent Task Manager", "12-STEP"),
    BUILD_DEPLOY_HISTORY("Build & Deploy History", "HISTORY"),
    SECURITY_AUDIT_CENTER("Security Audit Center", "SENTINEL"),
    LIVE_BASE_MONITOR("Live Base Monitor", "RPC 8453"),
    SHARED_PROJECT_REGISTRY("Shared Project & IP Registry", "IP-LINK"),
    NATIVE_ANALYTICS("Native Analytics & Accounting", "ANALYTICS"),
}

@Entity(tableName = "ai_dev_workspace_files")
data class DevWorkspaceFileEntity(
    @PrimaryKey val id: String,
    val relativePath: String,
    val moduleCategory: String, // SOURCE_INDEX, SANDBOX_KOTLIN, SOLIDITY_CONTRACT, ABI_BYTECODE, API_SCHEMA, MIGRATION, TEST_SUITE, DEPLOY_CONFIG, DOCUMENTATION
    val language: String, // KOTLIN, SOLIDITY, JSON, SQL, MARKDOWN, GRADLE
    val content: String,
    val previousContent: String = "",
    val branchName: String = "main",
    val versionNumber: Int = 1,
    val isSandboxEditable: Boolean = true,
    val isReadOnlyProjectRef: Boolean = false,
    val sha256Digest: String = "",
    val lastModifiedByAgent: String = "ANIKA ARCHITECT",
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "ai_dev_repo_history")
data class DevRepoCommitEntity(
    @PrimaryKey val id: String,
    val actionType: String, // BRANCH, COMMIT, DIFF_REVIEW, PR_DRAFT, MERGE, TAG_RELEASE, VERSION_TRACK, ROLLBACK
    val branchName: String,
    val releaseTag: String = "",
    val commitHash: String,
    val title: String,
    val diffSummary: String,
    val affectedPathsCsv: String,
    val authorAgent: String,
    val remoteRepoStatus: String = "LOCAL_SANDBOX_LEDGER",
    val isRolledBack: Boolean = false,
    val createdAtUtc: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "ai_dev_tool_registry")
data class DevToolRegistryEntity(
    @PrimaryKey val toolId: String,
    val category: String, // CODE, BUILD, REPO, CONTRACT, CUSTOM_AGENT_TOOL
    val displayName: String,
    val description: String,
    val interfaceSignature: String,
    val implementationSource: String,
    val inputSchemaJson: String,
    val outputSchemaJson: String,
    val permissionTier: String, // SANDBOX_AUTONOMOUS, PROJECT_READ_ONLY, OWNER_WALLET_GATED
    val versionTag: String = "1.0.0",
    val createdByAgent: String,
    val unitTestStatus: String = "PASSED", // PASSED, FAILED, STAGED
    val securityReviewStatus: String = "APPROVED_BY_SENTINEL", // APPROVED_BY_SENTINEL, AUDITED_BY_AUDITOR, PENDING
    val isCustomCreated: Boolean = false,
    val isEnabled: Boolean = true,
    val executionCount: Int = 0,
    val avgLatencyMs: Long = 0L,
    val lastOutputSummary: String = "",
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "ai_dev_build_reports")
data class DevBuildTestReportEntity(
    @PrimaryKey val id: String,
    val toolId: String,
    val reportType: String, // BUILD, MODULE_COMPILE, UNIT_TEST, INTEGRATION_TEST, ROBOLECTRIC_TEST, STATIC_ANALYSIS, ERROR_DIAGNOSIS, DEPENDENCY_CHECK, TEST_REPORT
    val targetScope: String,
    val status: String, // PASSED, WARNINGS, FAILED, ENV_UNAVAILABLE_ON_DEVICE
    val findingsCount: Int = 0,
    val summary: String,
    val detailLog: String,
    val triggeredByAgent: String,
    val durationMs: Long,
    val createdAtUtc: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "ai_dev_smart_contracts")
data class SmartContractArtifactEntity(
    @PrimaryKey val id: String,
    val contractName: String,
    val contractType: String, // ERC-721, ERC-1155, IP_REGISTRY, METADATA_REGISTRY, ROYALTY_SPLITTER, LICENSING_ACCOUNTING, PROVENANCE_VERIFIER
    val symbolOrTag: String,
    val soliditySource: String,
    val interfaceSource: String,
    val deployScriptSource: String,
    val upgradePlanSource: String,
    val testSuiteSource: String,
    val abiJson: String,
    val bytecodeHex: String,
    val ownerTreasuryAddress: String,
    val existingContractRef: String = "",
    val testingLabScore: Int = 0,
    val testingLabStatus: String = "STAGED",
    val gateResultsJson: String = "[]",
    val securityAuditNotes: String = "",
    val predictedAddress: String = "",
    val deployedAddress: String = "",
    val deployTxHash: String = "",
    val estimatedGasUnits: Long = 0L,
    val estimatedCostEth: String = "0.000000",
    val deploymentStatus: String = "STAGED", // STAGED, READY_FOR_WALLET_SIGNATURE, SUBMITTED, VERIFIED, EXISTING_BASE_REUSED
    val createdByAgent: String = "ANIKA ARCHITECT",
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "ai_dev_broadcast_batches")
data class BaseBroadcastBatchEntity(
    @PrimaryKey val id: String,
    val batchTitle: String,
    val targetContractName: String,
    val targetContractAddress: String,
    val contractStandard: String,
    val assetCount: Int,
    val totalDeclaredValueUsd: Double,
    val metadataBundleDigestSha256: String,
    val ipfsPinStatus: String,
    val simulatedCalldataHex: String,
    val estimatedGasUnits: Long,
    val gasPriceGwei: Double,
    val estimatedCostUsd: Double,
    val walletApprovalStatus: String, // AWAITING_OWNER_WALLET_SIGNATURE, SUBMITTED, CONFIRMED_VERIFIED, DECLINED
    val txHash: String = "",
    val verifiedBlockNumber: Long = 0L,
    val ledgerReconciliationId: String = "",
    val createdAtUtc: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "ai_dev_broadcast_items")
data class BaseBroadcastAssetItemEntity(
    @PrimaryKey val id: String,
    val batchId: String,
    val sourceRegistry: String, // VERIFIED_ASSET, MASTER_IP_CATALOG, MUSIC_ASSET_REGISTRY
    val sourceAssetId: String,
    val assetTitle: String,
    val assetCategory: String,
    val ownerDeclaredValueUsd: Double,
    val lockStatusInvariant: String = "UNLOCKED_AVAILABLE",
    val metadataJson: String,
    val contentDigestSha256: String,
    val cidReference: String,
    val matchedContractAddress: String,
    val broadcastStatus: String, // DISCOVERED, METADATA_PREPARED, BATCHED_SIMULATED, SUBMITTED, CONFIRMED_ONCHAIN
    val onchainTokenOrProofRef: String = "",
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "ai_dev_agent_profiles")
data class AgentDevCapabilityEntity(
    @PrimaryKey val id: String,
    val agentName: String,
    val roleTitle: String,
    val specialty: String,
    val devSandboxAccess: String = "SANDBOX_AUTONOMOUS",
    val prodWalletAccess: String = "OWNER_WALLET_SIGNATURE_REQUIRED",
    val assignedToolsCsv: String,
    val currentStage: String,
    val tasksCompleted: Int = 0,
    val status: String = "ACTIVE",
    val lastActionSummary: String,
    val lastActiveEpochMs: Long,
)

@Entity(tableName = "ai_dev_agent_tasks")
data class AgentDevTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val objective: String,
    val assignedAgentName: String,
    val currentCycleStage: String,
    val stageIndex: Int,
    val requiresOwnerWalletApproval: Boolean,
    val ownerApproved: Boolean = false,
    val status: String, // RUNNING, STAGE_COMPLETE, AWAITING_WALLET_APPROVAL, COMPLETED, BLOCKED
    val evidenceLog: String,
    val updatedAtUtc: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)
