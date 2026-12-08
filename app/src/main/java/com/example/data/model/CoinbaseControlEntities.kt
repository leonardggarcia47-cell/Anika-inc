package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Coinbase Account (Exchange / Hosted MCP Connector) order, USD/USDC conversion,
 * and internal portfolio transfer previews. Strictly isolated from Coinbase Wallet
 * self-custody signing permissions.
 */
@Entity(tableName = "cb_account_orders")
data class CbAccountOrderPreviewEntity(
    @PrimaryKey val id: String,
    val orderType: String, // "SPOT_ORDER_PREVIEW", "USD_USDC_CONVERSION", "PORTFOLIO_TRANSFER"
    val productPair: String, // e.g. "ETH-USD", "USD-USDC"
    val side: String, // "BUY", "SELL", "CONVERT", "TRANSFER"
    val amountLabel: String,
    val estimatedUsdValue: Double,
    val quotePriceUsd: Double,
    val status: String, // "PREVIEW_STAGED", "CREDENTIALS_REQUIRED", "BROKERAGE_PREVIEW_VERIFIED", "CANCELLED"
    val authBoundaryNote: String,
    val createdAtEpochMs: Long,
)

/**
 * Base Asset Registry linking on-chain Base tokens & NFTs to ANIKA divisions,
 * projects, Music Asset Registry entries, and IP Valuation records.
 */
@Entity(tableName = "cb_base_asset_links")
data class CbBaseAssetLinkEntity(
    @PrimaryKey val id: String,
    val assetSymbol: String,
    val assetName: String,
    val standard: String, // "NATIVE_ETH", "ERC-20", "ERC-721", "ERC-1155"
    val contractAddress: String,
    val ownerAddress: String,
    val balanceLabel: String,
    val linkedDivision: String,
    val linkedProjectOrIpTitle: String,
    val verificationStatus: String, // "RPC_VERIFIED", "UNVERIFIED", "INDEXED"
    val updatedAtEpochMs: Long,
)

/**
 * Payment Engine invoice & reconciliation records supporting Base Mainnet (8453)
 * USDC, ETH, and $ANIKA payments settled via Coinbase Wallet authorization.
 */
@Entity(tableName = "cb_payment_invoices")
data class CbPaymentInvoiceEntity(
    @PrimaryKey val id: String,
    val title: String,
    val assetSymbol: String, // "USDC", "ETH", "$ANIKA"
    val amountDecimal: String,
    val estimatedUsd: Double,
    val recipientAddress: String,
    val contractAddress: String?, // null for native ETH
    val eip681Uri: String,
    val calldataHex: String,
    val status: String, // "INVOICE_OPEN", "AWAITING_WALLET_SIGN", "CONFIRMED_ONCHAIN", "REVERTED", "PENDING_MEMPOOL"
    val txHash: String?,
    val verifiedBlockNumber: Long?,
    val createdAtEpochMs: Long,
)

/**
 * AgentKit & Security Control Center policy enforcement record.
 * Enforces explicit spending caps, destination allowlists, dual-integration
 * permission separation, and non-bypassable human approval.
 */
@Entity(tableName = "cb_agentkit_policies")
data class CbAgentKitSecurityPolicyEntity(
    @PrimaryKey val id: String,
    val maxTxUsd: Double,
    val dailySpendLimitUsd: Double,
    val spentTodayUsd: Double,
    val requireHumanApproval: Boolean,
    val enforceAllowlist: Boolean,
    val separateAccountAndWalletAuth: Boolean,
    val zeroPrivateKeysStored: Boolean,
    val updatedAtEpochMs: Long,
)

/**
 * Destination contract & recipient allowlist verified prior to transaction preview
 * or AgentKit proposal execution.
 */
@Entity(tableName = "cb_allowed_destinations")
data class CbAllowedDestinationEntity(
    @PrimaryKey val id: String,
    val address: String,
    val label: String,
    val category: String, // "TREASURY", "TOKEN_CONTRACT", "DEX_ROUTER", "MARKETPLACE"
    val chainId: Long,
    val isAllowed: Boolean,
    val createdAtEpochMs: Long,
)

/**
 * Shared audit ledger tracking Coinbase Account previews, Coinbase Wallet signature gates,
 * AI Transaction Analyst reviews, smart-contract inspections, and payment reconciliations.
 */
@Entity(tableName = "cb_control_audit_events")
data class CbControlAuditEventEntity(
    @PrimaryKey val id: String,
    val sourceLayer: String, // "COINBASE_ACCOUNT", "COINBASE_WALLET", "AGENTKIT_POLICY", "AI_ANALYST", "PAYMENT_ENGINE", "CONTRACT_WORKBENCH"
    val actionType: String,
    val targetOrPair: String,
    val amountOrValue: String,
    val status: String,
    val detailSummary: String,
    val txOrOrderRef: String,
    val timestampEpochMs: Long,
)
