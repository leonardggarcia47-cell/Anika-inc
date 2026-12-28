package com.example.tokenization

import com.example.data.model.AnikaSeedData
import com.example.lending.IpValuationEngine
import com.example.wallet.LeonardContractSpec
import com.example.wallet.LeonardGarciaRegistry

enum class TokenizationChain(
    val chainId: Long,
    val displayName: String,
    val shortLabel: String,
    val defaultRpcUrl: String,
    val explorerBaseUrl: String,
) {
    BASE_MAINNET(
        chainId = 8453L,
        displayName = "Base Mainnet",
        shortLabel = "Base 8453",
        defaultRpcUrl = "https://mainnet.base.org",
        explorerBaseUrl = "https://basescan.org",
    ),
    BSC_MAINNET(
        chainId = 56L,
        displayName = "BNB Smart Chain",
        shortLabel = "BSC 56",
        defaultRpcUrl = "https://bsc-dataseed.binance.org",
        explorerBaseUrl = "https://bscscan.com",
    ),
}

enum class TokenizationStudioTab(val label: String) {
    LIVE_STATUS("Live Token"),
    REGISTRY("Contracts"),
    CLANKER_RIGHTS("Rights V5"),
    TOKENIZE_IP("Tokenize IP"),
    TOOLS_BUILDER("Builder"),
}

enum class ClankerRightsAction(
    val label: String,
    val functionSignature: String,
    val requiresNewAdmin: Boolean,
    val description: String,
) {
    PROPOSE_TRANSFER(
        label = "Propose Transfer",
        functionSignature = "proposeCreatorRightsTransfer(address,address)",
        requiresNewAdmin = true,
        description = "Step 1 of 2-step safe transfer: current tokenAdmin proposes a new admin address.",
    ),
    ACCEPT_TRANSFER(
        label = "Accept Transfer",
        functionSignature = "acceptCreatorRightsTransfer(address)",
        requiresNewAdmin = false,
        description = "Step 2 of 2-step safe transfer: proposed newAdmin accepts creator rights.",
    ),
    CANCEL_TRANSFER(
        label = "Cancel Transfer",
        functionSignature = "cancelCreatorRightsTransfer(address)",
        requiresNewAdmin = false,
        description = "Cancels a pending creator rights transfer proposal before acceptance.",
    ),
    SAFE_TRANSFER(
        label = "Safe Direct Transfer",
        functionSignature = "safeTransferCreatorRights(address,address)",
        requiresNewAdmin = true,
        description = "Single-step transfer helper for moving creator rights directly to a verified admin.",
    ),
}

enum class GovernanceProposalStatus(val label: String) {
    STAGED_LOCAL("STAGED (LOCAL)"),
    TX_SUBMITTED("WALLET TX SUBMITTED"),
}

data class LiveTokenStatusReport(
    val chainId: Long,
    val chainName: String,
    val tokenAddress: String,
    val deployed: Boolean,
    val bytecodeBytes: Int,
    val name: String?,
    val symbol: String?,
    val decimals: Int?,
    val totalSupplyRaw: String?,
    val totalSupplyFormatted: String?,
    val ownerAddress: String?,
    val walletBalanceRaw: String?,
    val walletBalanceFormatted: String?,
    val explorerUrl: String,
    val rpcEndpoint: String,
    val checkedAtUtc: String,
)

data class ContractRegistryAuditItem(
    val spec: LeonardContractSpec,
    val hasBytecode: Boolean? = null,
    val bytecodeBytes: Int? = null,
    val ownerAddress: String? = null,
    val lastCheckedUtc: String? = null,
)

data class CreatorRightsProposalRecord(
    val id: String,
    val action: ClankerRightsAction,
    val chainId: Long,
    val tokenAddress: String,
    val newAdminAddress: String,
    val calldataHex: String,
    val eip681Uri: String,
    val status: GovernanceProposalStatus = GovernanceProposalStatus.STAGED_LOCAL,
    val walletTxHash: String? = null,
    val createdAtUtc: String,
    val notes: String = "",
)

enum class TokenizedAssetCategory(val label: String) {
    AUDIO_MASTER("Audio Master"),
    PATENT_DOCKET("Patent / Docket"),
    VISUAL_WORLD("Visual World"),
    AUTOMOTIVE_RWA("Automotive RWA"),
    LICENSING_DEED("Licensing Deed"),
    BRAND_EQUITY("Brand / IP Equity"),
}

enum class TokenizedAssetStandard(val code: String, val label: String) {
    ERC721("ERC721", "ERC-721 NFT"),
    ERC1155("ERC1155", "ERC-1155 Multi"),
    ERC20("ERC20", "ERC-20 Token"),
}

data class TokenizedAssetDraft(
    val id: String,
    val title: String,
    val category: TokenizedAssetCategory,
    val standard: TokenizedAssetStandard,
    val contractAddress: String,
    val tokenId: String,
    val symbol: String,
    val ownerWallet: String,
    val valuationUsd: Double,
    val borrowingBaseUsd: Double = valuationUsd * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE,
    val incomingRoyaltyBps: Int = 1000, // 10% incoming TO creator (0% paid out by creator)
    val provenanceSha256: String,
    val metadataJson: String,
    val sentToCollateralWallet: Boolean = false,
    val createdAtUtc: String,
    val notes: String = "",
)

data class TokenizationStudioUiState(
    val activeTab: TokenizationStudioTab = TokenizationStudioTab.LIVE_STATUS,
    val selectedChain: TokenizationChain = TokenizationChain.BASE_MAINNET,
    val inspectTokenInput: String = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
    val inspectWalletInput: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val liveTokenReport: LiveTokenStatusReport? = null,
    val registryAudits: List<ContractRegistryAuditItem> = LeonardGarciaRegistry.allContracts.map {
        ContractRegistryAuditItem(spec = it)
    },
    val rightsProposals: List<CreatorRightsProposalRecord> = emptyList(),
    val tokenizedAssets: List<TokenizedAssetDraft> = emptyList(),
    val isBusy: Boolean = false,
    val isWalletConnected: Boolean = false,
    val statusMessage: String = "Inspect live Base/BSC tokens, audit Anika contracts, govern Clanker V5 creator rights, or tokenize IP assets.",
    val errorMessage: String? = null,
)
