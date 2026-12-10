package com.example.nexus

import com.example.data.model.AssetAvailabilityStatus
import com.example.data.model.AssetClassificationType
import com.example.data.model.AssetTransferCategory
import com.example.data.model.IpLegalTransferType
import com.example.data.model.UniversalAssetCenterTab
import com.example.data.model.UniversalAssetRecordEntity
import com.example.data.model.UniversalAssetTransferRecordEntity
import com.example.data.model.UniversalTransferReceiptEntity

data class UniversalAssetCenterUiState(
    val selectedTab: UniversalAssetCenterTab = UniversalAssetCenterTab.ALL_ASSETS,
    val searchQuery: String = "",
    val selectedTypeFilter: AssetClassificationType? = null,
    val selectedStatusFilter: AssetAvailabilityStatus? = null,
    val assets: List<UniversalAssetRecordEntity> = emptyList(),
    val transfers: List<UniversalAssetTransferRecordEntity> = emptyList(),
    val receipts: List<UniversalTransferReceiptEntity> = emptyList(),
    val kpiSummary: UniversalAssetKpiSummary = UniversalAssetKpiSummary(),
    val isLoading: Boolean = false,
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
    val selectedAssetForDetail: UniversalAssetRecordEntity? = null,
    val selectedReceiptDetail: UniversalTransferReceiptEntity? = null,
    val isTransferDialogVisible: Boolean = false,
    val activeTransferAsset: UniversalAssetRecordEntity? = null,
    val selectedTransferCategory: AssetTransferCategory = AssetTransferCategory.INTERNAL_MOVEMENT,
    val transferDestinationInput: String = "ANIKA_NEXUS",
    val legalTransferType: IpLegalTransferType = IpLegalTransferType.OWNERSHIP_ASSIGNMENT,
    val legalConsiderationInput: String = "0.0",
    val legalRoyaltyInput: String = "0.0",
    val legalTerritoryInput: String = "Worldwide",
    val legalTermInput: String = "Perpetual",
    val isRegisterAssetDialogVisible: Boolean = false,
) {
    val filteredAssets: List<UniversalAssetRecordEntity>
        get() {
            var list = assets
            if (searchQuery.isNotBlank()) {
                val q = searchQuery.trim().lowercase()
                list = list.filter {
                    it.assetName.lowercase().contains(q) ||
                    it.universalAssetId.lowercase().contains(q) ||
                    it.assetType.lowercase().contains(q) ||
                    it.originApplication.lowercase().contains(q) ||
                    it.owner.lowercase().contains(q)
                }
            }
            if (selectedTypeFilter != null) {
                list = list.filter { it.assetType == selectedTypeFilter.name }
            }
            if (selectedStatusFilter != null) {
                list = list.filter { it.currentTransferStatus == selectedStatusFilter.name }
            }

            return when (selectedTab) {
                UniversalAssetCenterTab.ALL_ASSETS -> list
                UniversalAssetCenterTab.AVAILABLE -> list.filter { it.currentTransferStatus == AssetAvailabilityStatus.AVAILABLE.name }
                UniversalAssetCenterTab.TRANSFER_READY -> list.filter { it.currentTransferStatus == AssetAvailabilityStatus.TRANSFER_READY.name }
                UniversalAssetCenterTab.PENDING_TRANSFERS -> list.filter {
                    it.currentTransferStatus == AssetAvailabilityStatus.TRANSFER_PENDING.name ||
                    it.currentTransferStatus == AssetAvailabilityStatus.TRANSFER_PROCESSING.name ||
                    it.currentTransferStatus == AssetAvailabilityStatus.SETTLEMENT_PENDING.name
                }
                UniversalAssetCenterTab.RECEIVED -> list.filter { it.currentTransferStatus == AssetAvailabilityStatus.RECEIVED.name }
                UniversalAssetCenterTab.BLOCKCHAIN -> list.filter {
                    it.assetType == AssetClassificationType.NFT_BLOCKCHAIN.name ||
                    it.assetType == AssetClassificationType.FINANCIAL_INSTRUMENT.name
                }
                UniversalAssetCenterTab.IP_ASSETS -> list.filter {
                    it.assetType == AssetClassificationType.TRADEMARK_COPYRIGHT.name ||
                    it.assetType == AssetClassificationType.PATENT_INVENTION.name ||
                    it.assetType == AssetClassificationType.LICENSE_ROYALTY.name ||
                    it.assetType == AssetClassificationType.BUSINESS_IP.name
                }
                UniversalAssetCenterTab.MEDIA -> list.filter {
                    it.assetType == AssetClassificationType.MUSIC_AUDIO.name ||
                    it.assetType == AssetClassificationType.VIDEO_CARTOON.name ||
                    it.assetType == AssetClassificationType.DIGITAL_MEDIA.name
                }
                UniversalAssetCenterTab.PHYSICAL -> list.filter {
                    it.assetType == AssetClassificationType.PHYSICAL_RWA.name
                }
                UniversalAssetCenterTab.OWNERSHIP_RECORDS -> list.filter { it.ownershipEvidence.isNotBlank() }
                UniversalAssetCenterTab.VALUATION_RECORDS -> list.filter { it.ownerDeclaredValuationUsd > 0.0 }
                UniversalAssetCenterTab.TRANSFER_HISTORY -> list
                UniversalAssetCenterTab.MARKETPLACE_LISTINGS -> list.filter { it.marketplaceListingStatus.startsWith("LISTED") }
            }
        }
}
