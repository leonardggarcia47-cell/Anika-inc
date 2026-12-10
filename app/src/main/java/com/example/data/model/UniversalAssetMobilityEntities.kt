package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AssetClassificationType(
    val displayName: String,
    val categoryGroup: String,
) {
    MUSIC_AUDIO("Music & Audio Masters", "Media"),
    VIDEO_CARTOON("Videos & Cartoons", "Media"),
    SOFTWARE_CODE("Applications & Software Code", "Technology"),
    TRADEMARK_COPYRIGHT("Trademarks & Copyrights", "Intellectual Property"),
    PATENT_INVENTION("Patents & Inventions", "Intellectual Property"),
    CONTRACT_LEGAL("Contracts & Legal Documents", "Legal"),
    DIGITAL_MEDIA("Digital Media Assets", "Media"),
    NFT_BLOCKCHAIN("NFTs & Blockchain Assets", "Web3"),
    PHYSICAL_RWA("Physical & RWA Assets", "Physical"),
    FINANCIAL_INSTRUMENT("Financial Instruments & Ledgers", "Finance"),
    LICENSE_ROYALTY("Licenses & Royalty Rights", "Licensing"),
    BUSINESS_IP("Business Intellectual Property", "Enterprise"),
}

enum class AssetAvailabilityStatus(
    val label: String,
    val isTransferable: Boolean,
) {
    AVAILABLE("Available", true),
    IN_CUSTODY("In Custody", true),
    TRANSFER_READY("Transfer Ready", true),
    TRANSFER_PENDING("Transfer Pending", false),
    TRANSFER_PROCESSING("Transfer Processing", false),
    TRANSFERRED("Transferred", false),
    RECEIVED("Received", true),
    SETTLEMENT_PENDING("Settlement Pending", false),
    UNAVAILABLE("Unavailable", false),
    DISPUTED("Disputed", false),
    RESTRICTED_BY_EXTERNAL_REQUIREMENT("Restricted by External Requirement", false),
}

enum class AssetTransferCategory(
    val label: String,
    val description: String,
) {
    INTERNAL_MOVEMENT(
        "Internal Movement",
        "Cross-application synchronization and custody handoff between ANIKA ecosystem apps",
    ),
    EXTERNAL_DIGITAL_TRANSFER(
        "External Digital Transfer",
        "Dispatched tokens, NFTs, or files to external wallets or providers",
    ),
    LEGAL_RIGHTS_TRANSFER(
        "Legal Rights Transfer",
        "Binding legal assignment of ownership, licensing, copyright, or contractual rights",
    ),
}

enum class AssetTransferabilityClass(
    val label: String,
) {
    INTERNAL_ONLY("Internal Only"),
    CROSS_APP_SYNCABLE("Cross-App Syncable"),
    BLOCKCHAIN_TRANSFERABLE("Blockchain Transferable"),
    LEGAL_ASSIGNABLE("Legal Assignable"),
    UNIVERSALLY_TRANSFERABLE("Universally Transferable"),
}

enum class AssetTransferStatus(
    val label: String,
    val isTerminal: Boolean,
) {
    INITIATED("Initiated", false),
    VERIFYING("Verifying Ownership", false),
    ROUTING("Routing", false),
    AWAITING_AUTH("Awaiting Authorization", false),
    PROCESSING("Processing", false),
    SETTLING("Settlement Pending", false),
    COMPLETED("Completed", true),
    FAILED_RECOVERABLE("Failed (Recoverable)", false),
    CANCELLED("Cancelled", true),
}

enum class IpLegalTransferType(
    val label: String,
    val documentTitle: String,
) {
    OWNERSHIP_ASSIGNMENT("Ownership Assignment", "Master Intellectual Property Assignment Deed"),
    EXCLUSIVE_LICENSING("Exclusive Licensing", "Exclusive Commercial License Agreement"),
    NONEXCLUSIVE_LICENSING("Non-Exclusive Licensing", "Non-Exclusive Master Sync & Distribution License"),
    LIMITED_USE_LICENSING("Limited-Use Licensing", "Limited-Use Project Evaluation License"),
    ROYALTY_RIGHTS_ASSIGNMENT("Royalty Rights Assignment", "Music & Media Royalty Interest Assignment"),
    DISTRIBUTION_RIGHTS("Distribution Rights", "Commercial Media Distribution & Broadcast Grant"),
    COPYRIGHT_TRANSFER("Copyright Interest Transfer", "U.S. Copyright Title Assignment Agreement"),
    TRADEMARK_ASSIGNMENT("Trademark Assignment", "Registered Trademark Assignment Deed"),
    PATENT_ASSIGNMENT("Patent Assignment", "Patent Title & Technology Transfer Agreement"),
    CONTRACTUAL_RIGHTS_ASSIGNMENT("Contractual Rights Assignment", "Commercial Contract Rights Assignment"),
}

enum class UniversalAssetCenterTab(
    val label: String,
) {
    ALL_ASSETS("All Assets"),
    AVAILABLE("Available"),
    TRANSFER_READY("Transfer-Ready"),
    PENDING_TRANSFERS("Pending Transfers"),
    RECEIVED("Received"),
    BLOCKCHAIN("Blockchain Assets"),
    IP_ASSETS("IP Assets"),
    MEDIA("Media Assets"),
    PHYSICAL("Physical Assets"),
    OWNERSHIP_RECORDS("Ownership Records"),
    VALUATION_RECORDS("Valuation Records"),
    TRANSFER_HISTORY("Transfer History"),
    MARKETPLACE_LISTINGS("Marketplace Listings"),
}

@Entity(tableName = "universal_assets")
data class UniversalAssetRecordEntity(
    @PrimaryKey val universalAssetId: String,
    val assetName: String,
    val assetType: String, // AssetClassificationType.name
    val owner: String,
    val creator: String,
    val originApplication: String, // IP_LIQUIDATOR, ANIKA_INC, ANIKA_NEXUS, META_MUSE, GARCIA_SOUNDS, etc.
    val originalSource: String,
    val storageLocation: String,
    val fileOrContractRef: String,
    val version: String,
    val ownershipEvidence: String,
    val ownerDeclaredValuationUsd: Double,
    val otherValuationRecords: String,
    val transferabilityClassification: String, // AssetTransferabilityClass.name
    val currentCustodyLocation: String,
    val currentTransferStatus: String, // AssetAvailabilityStatus.name
    val relatedAgreementsCsv: String,
    val marketplaceListingStatus: String, // LISTED_FOR_LICENSING, LISTED_FOR_SALE, NOT_LISTED, PENDING_REVIEW
    val marketplacePriceUsd: Double,
    val contentDigestSha256: String,
    val transactionHistoryJson: String,
    val auditHistoryJson: String,
    val isAutoRegistered: Boolean,
    val isVaultLocked: Boolean = false, // Strictly false in UNLOCKED invariant
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "universal_asset_transfers")
data class UniversalAssetTransferRecordEntity(
    @PrimaryKey val transferId: String,
    val universalAssetId: String,
    val assetName: String,
    val movementCategory: String, // AssetTransferCategory.name
    val sourceApplication: String,
    val destinationApplicationOrWallet: String,
    val sourceCustody: String,
    val targetCustody: String,
    val transferType: String, // e.g. CROSS_APP_SYNC, BASE_MAINNET_ERC721, IP_ASSIGNMENT, etc.
    val initiatorActor: String,
    val ownerAuthorized: Boolean,
    val authorizationGateId: String,
    val transferStatus: String, // AssetTransferStatus.name
    val txHashOrReceiptRef: String,
    val networkChainId: Int, // 8453 for Base Mainnet
    val legalAgreementRef: String,
    val signedLegalDigestSha256: String,
    val reconciliationStatus: String, // UNRECONCILED, RECONCILED_CONFIRMED, DISCREPANCY
    val errorDetails: String,
    val retryCount: Int,
    val timestampUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "universal_transfer_receipts")
data class UniversalTransferReceiptEntity(
    @PrimaryKey val receiptId: String,
    val transferId: String,
    val universalAssetId: String,
    val assetTitle: String,
    val movementCategory: String,
    val sourceNode: String,
    val destinationNode: String,
    val transferDigestSha256: String,
    val blockOrTimestampUtc: String,
    val verifiedSigner: String,
    val receiptJson: String,
    val issuedAtEpochMs: Long,
)
