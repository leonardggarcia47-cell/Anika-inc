package com.example.web3

import com.example.data.model.AnikaSeedData
import com.example.lending.IpValuationEngine
import com.example.wallet.LeonardGarciaRegistry

enum class IpCollateralCategory(val label: String) {
    PATENT("Patent / Docket"),
    AUDIO_MASTER("Audio Master"),
    COPYRIGHT("Copyright / Media"),
    VAULT_CONTRACT("Smart Contract"),
    BRAND_DEED("Brand / RWA Deed"),
}

enum class IpTokenStandard(val code: String, val displayLabel: String) {
    ERC721("ERC721", "ERC-721 (NFT)"),
    ERC1155("ERC1155", "ERC-1155 (Multi)"),
    ERC20("ERC20", "ERC-20 (Fungible)"),
}

enum class IpCollateralWalletStatus(val label: String) {
    STAGED_LOCAL("STAGED (LOCAL)"),
    RPC_VERIFIED("ON-CHAIN VERIFIED"),
    RPC_NO_CODE("NO BYTECODE / UNVERIFIED"),
    WATCHED_IN_WALLET("ADDED TO WALLET"),
    SIGNED_ATTESTATION("EIP-191 SIGNED"),
    TX_SUBMITTED("WALLET TX SUBMITTED"),
    TX_CONFIRMED("TX CONFIRMED (BASE)"),
    TX_REVERTED("TX REVERTED"),
}

data class IpCollateralPreset(
    val id: String,
    val title: String,
    val category: IpCollateralCategory,
    val contractAddress: String,
    val tokenStandard: IpTokenStandard,
    val tokenId: String,
    val symbol: String,
    val decimals: Int,
    val description: String,
)

data class IpCollateralWalletRecord(
    val id: String,
    val title: String,
    val category: IpCollateralCategory,
    val walletAddress: String,
    val chainId: Long = LeonardGarciaRegistry.BASE_CHAIN_ID,
    val chainName: String = "Base Mainnet",
    val contractAddress: String,
    val tokenStandard: IpTokenStandard,
    val tokenId: String = "1",
    val symbol: String = "ANIKA-IP",
    val decimals: Int = 18,
    val valuationUsd: Double,
    val advanceRatePercent: Int = IpValuationEngine.ADVANCE_RATE_PERCENT,
    val borrowingBaseUsd: Double = valuationUsd * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE,
    val status: IpCollateralWalletStatus = IpCollateralWalletStatus.STAGED_LOCAL,
    val contractHasBytecode: Boolean? = null,
    val onChainBalanceRaw: String? = null,
    val ownerOfAddress: String? = null,
    val isVerifiedHolder: Boolean = false,
    val rpcEndpointUsed: String? = null,
    val attestationMessage: String? = null,
    val eip191SignatureHex: String? = null,
    val signatureVerified: Boolean = false,
    val walletTxHash: String? = null,
    val txReceiptStatus: String? = null,
    val txBlockNumber: Long? = null,
    val txGasUsed: Long? = null,
    val txCheckedAtUtc: String? = null,
    val gasPaymentMode: GasPaymentMode = GasPaymentMode.ETH_NATIVE,
    val gasTokenSymbol: String = "ETH",
    val eip681Uri: String = "",
    val notes: String = "",
    val updatedAtUtc: String = "",
) {
    val baseScanContractUrl: String
        get() = "https://basescan.org/address/$contractAddress"

    val baseScanTxUrl: String?
        get() = walletTxHash?.takeIf { it.startsWith("0x") && it.length == 66 }
            ?.let { "https://basescan.org/tx/$it" }
}

data class Web3IpCollateralUiState(
    val isCoinbaseWalletInstalled: Boolean = false,
    val isWalletConnected: Boolean = false,
    val connectedWalletAddress: String = "",
    val watchAddressInput: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val chainId: Long = LeonardGarciaRegistry.BASE_CHAIN_ID,
    val ethBalanceFormatted: String? = null,
    val txCount: Int? = null,
    val eip7702Delegate: String? = null,
    val activeRpcEndpoint: String = "https://mainnet.base.org",
    val isBusy: Boolean = false,
    val statusMessage: String = "Connect Coinbase Wallet or enter a Base (8453) address to verify and attach IP collateral.",
    val errorMessage: String? = null,
    val records: List<IpCollateralWalletRecord> = emptyList(),
    val presets: List<IpCollateralPreset> = defaultIpCollateralPresets(),
    val selectedGasMode: GasPaymentMode = GasPaymentMode.USDC_PAYMASTER,
    val gasComparison: GasFeeComparison? = null,
    val usdcBalanceFormatted: String? = null,
    val anikaBalanceFormatted: String? = null,
    val customGasTokenAddress: String = "",
    val customGasTokenSymbol: String = "TOKEN",
    val customGasTokenDecimals: Int = 18,
    val customGasTokenBalanceFormatted: String? = null,
    val paymasterUrlInput: String = "",
    val paymasterProbeResult: PaymasterProbeResult? = null,
    val gasPermitMessage: String? = null,
    val gasPermitSignatureHex: String? = null,
    val gasPermitSignatureVerified: Boolean = false,
    val automationConfig: AutomationConfig = AutomationConfig(),
    val isPipelineRunning: Boolean = false,
    val pipelineSteps: List<AutomationStepResult> = emptyList(),
    val gasRailRecommendation: GasRailRecommendation? = null,
    val rpcFailoverSummary: String? = null,
    val lastWebhookResult: WebhookPushResult? = null,
    val userOpDraftJson: String? = null,
) {
    val activeWalletAddress: String
        get() = connectedWalletAddress.ifBlank { watchAddressInput.trim() }

    val totalValuationUsd: Double
        get() = records.sumOf { it.valuationUsd }

    val totalBorrowingBaseUsd: Double
        get() = records.sumOf { it.borrowingBaseUsd }

    val verifiedOnChainCount: Int
        get() = records.count { it.contractHasBytecode == true }
}

fun defaultIpCollateralPresets(): List<IpCollateralPreset> = listOf(
    IpCollateralPreset(
        id = "preset_ip_vault",
        title = "IPCollateralVault Deed",
        category = IpCollateralCategory.VAULT_CONTRACT,
        contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
        tokenStandard = IpTokenStandard.ERC1155,
        tokenId = "1",
        symbol = "ANIKA-IP",
        decimals = 0,
        description = "Base Mainnet IP collateralization vault contract.",
    ),
    IpCollateralPreset(
        id = "preset_anika_token",
        title = "ANIKA Ecosystem Token",
        category = IpCollateralCategory.BRAND_DEED,
        contractAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
        tokenStandard = IpTokenStandard.ERC20,
        tokenId = "0",
        symbol = "ANIKA",
        decimals = 18,
        description = "Core ANIKA ERC-20 token contract on Base Mainnet (8453).",
    ),
)
