package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "nexus_toolbox_workspaces")
data class NexusWorkspaceEntity(
    @PrimaryKey val id: String,
    val workspaceNumber: Int,
    val name: String,
    val division: String,
    val linkedIpAssetId: String,
    val linkedIpAssetTitle: String,
    val templateKey: String,
    val contractName: String,
    val symbolOrTag: String,
    val ownerTreasuryAddress: String,
    val bytecodeHex: String,
    val solidityPreview: String,
    val abiJson: String,
    val networkName: String = "Base Mainnet",
    val chainId: Long = 8453L,
    val factoryName: String = "Coinbase Smart Contract Factory",
    val factoryAddress: String = "0x4e59b44847b379578588920cA78FbF26c0B4956C",
    val maxGasGwei: Double = 0.05,
    val compileStatus: String = "STAGED", // "STAGED", "COMPILED", "COMPILE_ERROR"
    val securityStatus: String = "STAGED", // "STAGED", "VERIFIED", "ISSUES_FOUND"
    val founderApproved: Boolean = false,
    val founderApprovedBy: String = "",
    val founderApprovedAtUtc: String = "",
    val deploymentStatus: String = "STAGED", // "STAGED", "AWAITING_SIGNATURE", "SUBMITTED", "VERIFIED"
    val predictedAddress: String = "",
    val deployedAddress: String = "",
    val lastTxHash: String = "",
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "nexus_security_checks")
data class NexusSecurityCheckEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val contractName: String,
    val checkCode: String,
    val checkTitle: String,
    val severity: String, // "PASS", "LOW", "MEDIUM", "HIGH"
    val passed: Boolean,
    val details: String,
    val verifiedAtUtc: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "nexus_deployment_records")
data class NexusDeploymentRecordEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val workspaceName: String,
    val contractName: String,
    val templateKey: String,
    val factoryName: String,
    val factoryAddress: String,
    val chainId: Long = 8453L,
    val deployerAddress: String,
    val predictedAddress: String,
    val deployedAddress: String,
    val txHash: String,
    val founderApproved: Boolean,
    val founderApprovedBy: String,
    val walletAuthorized: Boolean,
    val cdpStatusAtDeploy: String,
    val estimatedGasUnits: Long,
    val gasPriceGwei: Double,
    val sponsoredByPaymaster: Boolean,
    val status: String, // "STAGED", "AWAITING_FOUNDER_APPROVAL", "SIGNED_SUBMITTED", "VERIFIED"
    val timestampUtc: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "nexus_gas_sponsorship_ledger")
data class NexusGasSponsorshipLedgerEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val workspaceName: String,
    val operationType: String,
    val chainId: Long = 8453L,
    val estimatedGasUnits: Long,
    val gasPriceGwei: Double,
    val sponsoredEthAmount: Double,
    val sponsoredUsdAmount: Double,
    val paymasterStatus: String, // "CDP_CREDENTIALS_REQUIRED", "LOCAL_BUDGET_RESERVED", "ONCHAIN_SPONSORED"
    val accountingStatus: String, // "STAGED", "RECORDED", "VERIFIED"
    val txReference: String,
    val notes: String,
    val timestampUtc: String,
    val createdAtEpochMs: Long,
)
