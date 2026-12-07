package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Universal Agent Registry entity for ANIKA NEXUS Universal Connect v1.0.
 */
@Entity(tableName = "universal_agents")
data class UniversalAgentEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val platformType: String, // OPENAI, ANTHROPIC, GEMINI, COINBASE, CUSTOM_AGENT, ENTERPRISE_API
    val protocol: String, // MCP, A2A, REST, GRAPHQL, PAYMENT, IDENTITY
    val status: String, // CONNECTED, AUTHENTICATED, AUTHORIZED, FAILED, OFFLINE
    val capabilities: String, // comma-separated or JSON list of capabilities
    val assignedDivision: String, // EXECUTIVE, FINANCE, ENGINEERING, RESEARCH, MARKETING, SECURITY, OPERATIONS
    val activeWalletAddress: String?,
    val spendingBudgetUsd: Double,
    val spentAmountUsd: Double,
    val requiresApprovalForPayments: Boolean,
    val lastActiveEpochMs: Long,
    val builderCode: String? = null,
)

/**
 * Universal Connection entity for third-party APIs, MCP servers, and data sources.
 */
@Entity(tableName = "universal_connections")
data class UniversalConnectionEntity(
    @PrimaryKey
    val id: String,
    val providerName: String,
    val connectionType: String, // MCP_SERVER, A2A_PEER, REST_API, GRAPHQL, WEBHOOK, COINBASE_PAYMENT
    val endpointUrl: String,
    val authStatus: String, // AUTHENTICATED, EXPIRED, REVOKED, PENDING
    val scopes: String,
    val lastSyncEpochMs: Long,
)

/**
 * Agent Task Delegation entity for A2A collaboration and multi-agent workflows.
 */
@Entity(tableName = "agent_task_delegations")
data class AgentTaskDelegationEntity(
    @PrimaryKey
    val id: String,
    val sourceAgentId: String,
    val targetAgentId: String,
    val taskTitle: String,
    val payload: String,
    val status: String, // PENDING_APPROVAL, DELEGATED, EXECUTING, COMPLETED, FAILED
    val resultSummary: String,
    val usdcCost: Double,
    val createdAtEpochMs: Long,
    val completedAtEpochMs: Long,
)

/**
 * Coinbase & x402 Payment Ledger entity for agent transactions and gas tracking.
 */
@Entity(tableName = "agent_payment_records")
data class AgentPaymentRecordEntity(
    @PrimaryKey
    val id: String,
    val agentId: String,
    val recipientService: String,
    val paymentProtocol: String, // COINBASE_MCP, WALLET_MCP, X402_PAY_PER_REQUEST, CHECKOUTS_API
    val amountUsd: Double,
    val assetSymbol: String, // USDC, ETH
    val txHash: String,
    val status: String, // SETTLED, PENDING_APPROVAL, REJECTED
    val verificationEvidence: String,
    val timestampEpochMs: Long,
)

/**
 * Immutable audit trail for all universal agent actions.
 */
@Entity(tableName = "nexus_audit_ledger")
data class NexusAuditLedgerEntity(
    @PrimaryKey
    val id: String,
    val agentId: String,
    val actionCategory: String, // REGISTRATION, DELEGATION, PAYMENT, PERMISSION_CHANGE, TOOL_CALL
    val summary: String,
    val verificationEvidence: String,
    val epochMs: Long,
)
