package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "garcia_live_base_assets")
data class LiveBaseAssetQuoteEntity(
    @PrimaryKey val id: String,
    val symbol: String,
    val name: String,
    val assetClass: String, // "NATIVE", "TOKEN", "CONTRACT_RWA", "EXCHANGE_TOKEN"
    val standard: String,
    val contractAddress: String,
    val decimals: Int,
    val deploymentStatus: String, // "LIVE_DEPLOYED", "RPC_VERIFIED" (never DRAFT)
    val bytecodeBytes: Int,
    val ownerAddress: String,
    val walletBalanceDecimal: Double,
    val totalSupplyFormatted: String,
    val unitPriceUsd: Double,
    val holdingValueUsd: Double,
    val priceSource: String,
    val tradeRouteTarget: String,
    val baseScanUrl: String,
    val lastSyncedBlock: Long,
    val lastSyncedUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "garcia_exchange_agents")
data class ExchangeAgentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val role: String,
    val systemPrompt: String,
    val assignedSkillIdsCsv: String,
    val maxTradeUsd: Double,
    val autoStopDrawdownPct: Double,
    val isAutoStopArmed: Boolean,
    val isKillSwitchTripped: Boolean,
    val status: String, // "LIVE", "PAUSED", "STOP_LOSS_TRIPPED", "TESTING"
    val lastTestSummary: String,
    val runCount: Int,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "garcia_exchange_skills")
data class ExchangeSkillEntity(
    @PrimaryKey val id: String,
    val skillKey: String,
    val title: String,
    val category: String,
    val description: String,
    val inputSchemaSummary: String,
    val executionPromptTemplate: String,
    val isEnabled: Boolean,
    val executionCount: Int,
    val lastOutputSummary: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "garcia_execution_records")
data class ExchangeExecutionRecordEntity(
    @PrimaryKey val id: String,
    val orderOrSwapType: String, // "BASE_SWAP", "COINBASE_ORDER_PREVIEW", "ORDER_EDIT", "ORDER_CANCEL"
    val pairOrRoute: String,
    val side: String, // "SWAP", "BUY", "SELL"
    val amountInLabel: String,
    val amountOutLabel: String,
    val estimatedUsd: Double,
    val commissionOrGasUsd: Double,
    val slippageBps: Int,
    val routerOrExchangeTarget: String,
    val calldataHex: String,
    val txHashOrOrderId: String,
    val status: String, // "STAGED_HUMAN_APPROVAL", "SUBMITTED", "CONFIRMED", "CANCELLED"
    val baseBlockNumber: Long,
    val createdAtUtc: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "garcia_agent_comms")
data class AgentCommsMessageEntity(
    @PrimaryKey val id: String,
    val fromAgentId: String,
    val fromAgentName: String,
    val toAgentId: String,
    val toAgentName: String,
    val topic: String,
    val messagePayload: String,
    val verificationHash: String,
    val taskStatus: String,
    val timestampUtc: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "garcia_built_tools")
data class BuiltAgentToolEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val specSummary: String,
    val actionInstruction: String,
    val generatedImplementation: String,
    val testStatus: String, // "PASSED", "STAGED", "FAILED"
    val isPublishedToLauncher: Boolean,
    val createdByAgent: String,
    val runCount: Int,
    val lastRunResult: String,
    val updatedAtEpochMs: Long,
)
