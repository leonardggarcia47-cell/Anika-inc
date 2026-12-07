package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blockchain_networks")
data class BlockchainNetworkEntity(
    @PrimaryKey val id: String,
    val chainId: Long,
    val networkName: String, // Base Mainnet, Ethereum, Polygon, Arbitrum, Optimism, Solana
    val rpcEndpointUrl: String,
    val nativeCurrency: String,
    val isPrimary: Boolean,
    val healthStatus: String, // REGISTERED, CONNECTED, AUTHENTICATED, OPERATIONAL, DEGRADED, FAILED
    val lastBlockNumber: Long,
    val lastLatencyMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "tokenized_assets")
data class TokenizedAssetEntity(
    @PrimaryKey val id: String,
    val assetCategory: String, // IP, MUSIC, FILM, REAL_ESTATE, VEHICLE, EQUIPMENT, COLLECTIBLE, ROYALTY
    val assetName: String,
    val ownerController: String,
    val valuationUsd: Double,
    val tokenStandard: String, // ERC-20, ERC-721, ERC-1155, SPL
    val contractAddress: String,
    val chainId: Long,
    val status: String, // REGISTERED, MINTED, VAULTED, PLEDGED
    val documentationRef: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "smart_contracts")
data class SmartContractEntity(
    @PrimaryKey val id: String,
    val contractName: String,
    val contractType: String, // ERC20, ERC721, ERC1155, PROXY, VAULT, ROUTER
    val address: String,
    val chainId: Long,
    val abiSummary: String,
    val isVerified: Boolean,
    val deploymentTimestampEpochMs: Long,
)

@Entity(tableName = "cross_chain_transfers")
data class CrossChainTransferEntity(
    @PrimaryKey val id: String,
    val sourceChainId: Long,
    val destChainId: Long,
    val assetSymbol: String,
    val amount: Double,
    val bridgeProvider: String, // Wormhole, Stargate, Celer, Native
    val status: String, // PENDING, CONFIRMED, COMPLETED, FAILED
    val txHash: String,
    val timestampEpochMs: Long,
)

@Entity(tableName = "blockchain_security_alerts")
data class BlockchainSecurityAlertEntity(
    @PrimaryKey val id: String,
    val alertLevel: String, // LOW, MEDIUM, HIGH, CRITICAL
    val category: String, // GAS_SPIKE, REPUTATION, RPC_FAILOVER, UNAUTHORIZED_ATTEMPT
    val description: String,
    val recommendation: String,
    val resolved: Boolean,
    val timestampEpochMs: Long,
)
