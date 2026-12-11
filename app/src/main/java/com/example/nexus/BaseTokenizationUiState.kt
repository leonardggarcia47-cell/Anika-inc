package com.example.nexus

import com.example.data.model.AnikaSeedData
import com.example.data.model.SmartContractArtifactEntity
import com.example.data.model.SmartContractEntity
import com.example.data.model.TokenizedAssetEntity
import com.example.wallet.LeonardContractSpec
import com.example.wallet.LeonardGarciaRegistry

enum class BaseTokenizationTab(val title: String) {
    ASSET_TOKENIZATION("Asset Tokenization"),
    TOKENIZED_PORTFOLIO("Tokenized Portfolio"),
    CONTRACT_STUDIO("Contract Studio & Lab"),
    CONTRACT_OPERATIONS("Contract Operations"),
}

data class BaseTokenizationUiState(
    val activeTab: BaseTokenizationTab = BaseTokenizationTab.ASSET_TOKENIZATION,
    val tokenizedAssets: List<TokenizedAssetEntity> = emptyList(),
    val smartContracts: List<SmartContractEntity> = emptyList(),
    val contractArtifacts: List<SmartContractArtifactEntity> = emptyList(),
    val verifiedBaseContracts: List<LeonardContractSpec> = LeonardGarciaRegistry.allContracts,
    val selectedContractId: String? = null,
    val selectedArtifactId: String? = null,
    val lastElevenGateResults: List<ContractTestingGateResult> = emptyList(),
    val isBusy: Boolean = false,
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
    val baseGasPriceGwei: Double = 0.005,
    val baseBlockNumber: Long = 22450110L,
    val validatorAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    val anikaTokenAddress: String = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
    val defaultErc721Address: String = "0x7b95cd086E6eF5920df160f3E0Fcc8D8887212cA", // AnikaNFT
    val defaultErc1155Address: String = "0x389cC9023f7b9D1128A7F68fCf3D6014910E3f33", // IPCollateralVault
)
