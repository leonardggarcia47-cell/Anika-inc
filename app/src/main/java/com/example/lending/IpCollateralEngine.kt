package com.example.lending

import com.example.data.model.AnikaSeedData
import com.example.data.model.RecipeDeedEntry
import com.example.data.model.VerifiedAssetRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class BaseIpCategory(
    val key: String,
    val title: String,
    val subtitle: String,
    val layerBadge: String,
) {
    ONCHAIN_CONTRACTS(
        key = "ONCHAIN_CONTRACTS",
        title = "Base L2 Smart Contracts & Vaults",
        subtitle = "Chain ID 8453 • ERC-20 / ERC-721 / Collateral Vaults",
        layerBadge = "L2 ONCHAIN",
    ),
    PATENTS_ALGORITHMS(
        key = "PATENTS_ALGORITHMS",
        title = "Patents, Dockets & Algorithmic IP",
        subtitle = "USPTO Cryptographic Deeds & Neural Dispatch Engines",
        layerBadge = "USPTO / DOCKET",
    ),
    CREATIVE_CATALOG(
        key = "CREATIVE_CATALOG",
        title = "Sound Frequency & Visual Worlds IP",
        subtitle = "432/528 Hz Catalogs, Animated Series & Media Rights",
        layerBadge = "MEDIA IP",
    ),
    REAL_ESTATE_RESERVES(
        key = "REAL_ESTATE_RESERVES",
        title = "Real Estate, Fleet & Credit Reserves",
        subtitle = "Statutory Deeds, Supercar MSOs & Master Credit Lines",
        layerBadge = "REAL ASSETS",
    ),
}

data class BaseIpAssetNode(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: BaseIpCategory,
    val identifier: String,
    val tokenStandard: String?,
    val contractAddress: String?,
    val valuationUsd: Double,
    val impliedAnnualRevenueUsd: Double,
    val borrowingBaseUsd: Double,
    val encumberedUsd: Double,
    val statusBadge: String,
    val explorerUrl: String? = null,
) {
    val netAvailableUsd: Double
        get() = (borrowingBaseUsd - encumberedUsd).coerceAtLeast(0.0)
}

data class BaseIpCategoryGroup(
    val category: BaseIpCategory,
    val assets: List<BaseIpAssetNode>,
    val totalValuationUsd: Double,
    val totalBorrowingBaseUsd: Double,
    val totalEncumberedUsd: Double,
)

data class BaseIpHierarchySnapshot(
    val groups: List<BaseIpCategoryGroup>,
    val totalAssetCount: Int,
    val totalValuationUsd: Double,
    val totalBorrowingBaseUsd: Double,
    val totalEncumberedUsd: Double,
)

data class IpValuationResult(
    val assetId: String,
    val assetTitle: String,
    val annualRevenueUsd: Double,
    val riskMultiplier: Double,
    val assetValuationUsd: Double,
    val advanceRatePercent: Int,
    val borrowingBaseLimitUsd: Double,
    val existingLiensUsd: Double,
    val availableCollateralUsd: Double,
)

data class CollateralLienRecord(
    val id: String,
    val assetId: String,
    val assetTitle: String,
    val amountUsd: Double,
    val destinationAccount: String,
    val backendTxId: String?,
    val status: String,
    val timestampEpochMs: Long,
)

data class CollateralLedgerState(
    val selectedAssetId: String = "ip_vault",
    val selectedAssetTitle: String = "IPCollateralVault (GUA-IP)",
    val creditLimitUsd: Double = 0.0,
    val drawnAmountUsd: Double = 0.0,
    val activeCreditUsd: Double = 0.0,
    val liens: List<CollateralLienRecord> = emptyList(),
) {
    val activeLiensCount: Int get() = liens.size
    val remainingAvailableUsd: Double get() = (creditLimitUsd - drawnAmountUsd).coerceAtLeast(0.0)
}

data class RemoteAuthVerificationResult(
    val verified: Boolean,
    val walletAddress: String,
    val tokenHolderVerified: Boolean,
    val contractAddress: String,
    val message: String,
)

data class RemoteWithdrawResult(
    val transactionId: String,
    val amountUsd: Double,
    val remainingCreditUsd: Double,
    val railStatus: String,
)

object IpValuationEngine {
    const val DEFAULT_RISK_MULTIPLIER = 8.5
    const val BORROWING_BASE_ADVANCE_RATE = 0.50
    const val ADVANCE_RATE_PERCENT = 50

    fun computeValuation(
        assetId: String,
        assetTitle: String,
        annualRevenueUsd: Double,
        riskMultiplier: Double = DEFAULT_RISK_MULTIPLIER,
        existingLiensUsd: Double = 0.0,
    ): Result<IpValuationResult> {
        if (annualRevenueUsd.isNaN() || annualRevenueUsd.isInfinite() || annualRevenueUsd <= 0.0) {
            return Result.failure(IllegalArgumentException("Annual revenue must be a positive USD figure."))
        }
        if (riskMultiplier.isNaN() || riskMultiplier.isInfinite() || riskMultiplier <= 0.0 || riskMultiplier > 25.0) {
            return Result.failure(IllegalArgumentException("Risk multiplier must be between 0.1 and 25.0 (default 8.5)."))
        }
        val safeLiens = existingLiensUsd.coerceAtLeast(0.0)
        val valuation = annualRevenueUsd * riskMultiplier
        val borrowingBase = valuation * BORROWING_BASE_ADVANCE_RATE
        val available = (borrowingBase - safeLiens).coerceAtLeast(0.0)
        return Result.success(
            IpValuationResult(
                assetId = assetId,
                assetTitle = assetTitle,
                annualRevenueUsd = annualRevenueUsd,
                riskMultiplier = riskMultiplier,
                assetValuationUsd = valuation,
                advanceRatePercent = ADVANCE_RATE_PERCENT,
                borrowingBaseLimitUsd = borrowingBase,
                existingLiensUsd = safeLiens,
                availableCollateralUsd = available,
            )
        )
    }
}

object CollateralLedgerManager {

    fun updateCreditLimit(
        current: CollateralLedgerState,
        assetId: String,
        assetTitle: String,
        borrowingBaseLimitUsd: Double,
    ): CollateralLedgerState {
        val safeLimit = borrowingBaseLimitUsd.coerceAtLeast(0.0)
        val activeCredit = (safeLimit - current.drawnAmountUsd).coerceAtLeast(0.0)
        return current.copy(
            selectedAssetId = assetId,
            selectedAssetTitle = assetTitle,
            creditLimitUsd = safeLimit,
            activeCreditUsd = activeCredit,
        )
    }

    fun validateAndRecordDrawdown(
        current: CollateralLedgerState,
        requestedAmountUsd: Double,
        destinationAccount: String,
        backendTxId: String? = null,
    ): Result<CollateralLedgerState> {
        if (requestedAmountUsd.isNaN() || requestedAmountUsd.isInfinite() || requestedAmountUsd <= 0.0) {
            return Result.failure(IllegalArgumentException("Drawdown amount must be greater than $0.00."))
        }
        if (current.creditLimitUsd <= 0.0) {
            return Result.failure(IllegalStateException("Compute a valid IP Valuation & Borrowing Base before drawing credit."))
        }
        val available = current.remainingAvailableUsd
        if (requestedAmountUsd > available + 0.0001) {
            return Result.failure(
                IllegalStateException(
                    String.format(
                        Locale.US,
                        "Requested drawdown ($%,.2f) exceeds 50%% borrowing base available collateral ($%,.2f).",
                        requestedAmountUsd,
                        available,
                    )
                )
            )
        }
        val nextDrawn = current.drawnAmountUsd + requestedAmountUsd
        val nextActive = (current.creditLimitUsd - nextDrawn).coerceAtLeast(0.0)
        val lien = CollateralLienRecord(
            id = "LIEN-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
            assetId = current.selectedAssetId,
            assetTitle = current.selectedAssetTitle,
            amountUsd = requestedAmountUsd,
            destinationAccount = destinationAccount.ifBlank { "Treasury Operating Ledger" },
            backendTxId = backendTxId,
            status = if (backendTxId != null) "DISBURSED_BAAS" else "LEDGER_VALIDATED",
            timestampEpochMs = System.currentTimeMillis(),
        )
        return Result.success(
            current.copy(
                drawnAmountUsd = nextDrawn,
                activeCreditUsd = nextActive,
                liens = listOf(lien) + current.liens,
            )
        )
    }
}

object BaseIpArchitectureBuilder {

    fun buildSnapshot(
        verifiedAssets: List<VerifiedAssetRecord>,
        recipeDeeds: List<RecipeDeedEntry>,
    ): BaseIpHierarchySnapshot {
        val contractNodes = AnikaSeedData.anikaBaseContracts.mapIndexed { idx, spec ->
            val std = when (spec.tag) {
                "NFT", "ELAMBO" -> "ERC721"
                "VAULT", "ROYALTY" -> "ERC1155"
                else -> "ERC20"
            }
            val baseValuation = when (spec.name) {
                "IPCollateralVault" -> 24_500_000.0
                "AnikaToken" -> 12_000_000.0
                "AnikaNFT" -> 4_250_000.0
                "AnikaRoyaltySplitter" -> 3_400_000.0
                else -> 1_700_000.0
            }
            val rev = baseValuation / IpValuationEngine.DEFAULT_RISK_MULTIPLIER
            BaseIpAssetNode(
                id = "contract_${spec.name}_$idx",
                title = "${spec.name} (${spec.tag})",
                subtitle = spec.description,
                category = BaseIpCategory.ONCHAIN_CONTRACTS,
                identifier = spec.address,
                tokenStandard = std,
                contractAddress = spec.address,
                valuationUsd = baseValuation,
                impliedAnnualRevenueUsd = rev,
                borrowingBaseUsd = baseValuation * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE,
                encumberedUsd = 0.0,
                statusBadge = "$std • BASE 8453",
                explorerUrl = spec.baseScanUrl,
            )
        }

        val patentNodes = buildList {
            verifiedAssets.filter { !it.docketOrReceipt.startsWith("SR-") }.forEach { rec ->
                val valuation = rec.valuationUsd.toDouble()
                add(
                    BaseIpAssetNode(
                        id = "verified_${rec.id}",
                        title = rec.title,
                        subtitle = rec.subtitle,
                        category = BaseIpCategory.PATENTS_ALGORITHMS,
                        identifier = rec.docketOrReceipt,
                        tokenStandard = null,
                        contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                        valuationUsd = valuation,
                        impliedAnnualRevenueUsd = valuation / IpValuationEngine.DEFAULT_RISK_MULTIPLIER,
                        borrowingBaseUsd = valuation * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE,
                        encumberedUsd = 0.0,
                        statusBadge = rec.statusBadge,
                        explorerUrl = rec.explorerUrl,
                    )
                )
            }
            recipeDeeds.filter { it.category == "IP & Patent Asset" }.forEach { deed ->
                val valuation = deed.valuationUsd.toDouble()
                val borrowed = deed.considerationBorrowedUsd.toDouble()
                add(
                    BaseIpAssetNode(
                        id = "deed_${deed.id}",
                        title = deed.title,
                        subtitle = deed.settlementRail,
                        category = BaseIpCategory.PATENTS_ALGORITHMS,
                        identifier = deed.deedIdentifier,
                        tokenStandard = "ERC721",
                        contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                        valuationUsd = valuation,
                        impliedAnnualRevenueUsd = valuation / IpValuationEngine.DEFAULT_RISK_MULTIPLIER,
                        borrowingBaseUsd = valuation * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE,
                        encumberedUsd = borrowed,
                        statusBadge = "IP DEED • ${deed.date}",
                        explorerUrl = AnikaSeedData.VALIDATOR_BASESCAN_URL,
                    )
                )
            }
        }

        val creativeNodes = AnikaSeedData.worldProjects.mapIndexed { idx, project ->
            val valuation = 4_250_000.0 - (idx * 650_000.0).coerceAtMost(2_000_000.0)
            BaseIpAssetNode(
                id = "creative_${project.id}",
                title = project.title,
                subtitle = "${project.medium} • ${project.synopsis}",
                category = BaseIpCategory.CREATIVE_CATALOG,
                identifier = project.arcLabel,
                tokenStandard = "ERC721",
                contractAddress = "0x7b95cd086E6eF5920df160f3E0Fcc8D8887212cA",
                valuationUsd = valuation,
                impliedAnnualRevenueUsd = valuation / IpValuationEngine.DEFAULT_RISK_MULTIPLIER,
                borrowingBaseUsd = valuation * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE,
                encumberedUsd = 0.0,
                statusBadge = project.medium.uppercase(Locale.US),
                explorerUrl = "https://basescan.org/address/0x7b95cd086E6eF5920df160f3E0Fcc8D8887212cA",
            )
        } + BaseIpAssetNode(
            id = "creative_sound_432_528",
            title = "432 Hz / 528 Hz Master Audio Catalog",
            subtitle = "92 BPM Harmonic House Productions & Suno/Spotify Masters",
            category = BaseIpCategory.CREATIVE_CATALOG,
            identifier = "ANIKA-AUDIO-MASTER-432-528",
            tokenStandard = "ERC1155",
            contractAddress = "0x4754cc66d555a6055CeB9D04f7Bb6261518AE0B3",
            valuationUsd = 5_100_000.0,
            impliedAnnualRevenueUsd = 600_000.0,
            borrowingBaseUsd = 2_550_000.0,
            encumberedUsd = 0.0,
            statusBadge = "ROYALTY SPLITTER",
            explorerUrl = "https://basescan.org/address/0x4754cc66d555a6055CeB9D04f7Bb6261518AE0B3",
        )

        val realAssetNodes = buildList {
            verifiedAssets.filter { it.docketOrReceipt.startsWith("SR-") }.forEach { rec ->
                val valuation = rec.valuationUsd.toDouble()
                add(
                    BaseIpAssetNode(
                        id = "verified_${rec.id}",
                        title = rec.title,
                        subtitle = rec.subtitle,
                        category = BaseIpCategory.REAL_ESTATE_RESERVES,
                        identifier = rec.docketOrReceipt,
                        tokenStandard = null,
                        contractAddress = "0x7181cE8c3cA95825fcC66dcafB105d054A658C39",
                        valuationUsd = valuation,
                        impliedAnnualRevenueUsd = valuation / IpValuationEngine.DEFAULT_RISK_MULTIPLIER,
                        borrowingBaseUsd = valuation * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE,
                        encumberedUsd = 0.0,
                        statusBadge = rec.statusBadge,
                        explorerUrl = rec.explorerUrl,
                    )
                )
            }
            recipeDeeds.filter { it.category != "IP & Patent Asset" }.forEach { deed ->
                val valuation = deed.valuationUsd.toDouble()
                add(
                    BaseIpAssetNode(
                        id = "deed_${deed.id}",
                        title = deed.title,
                        subtitle = deed.settlementRail,
                        category = BaseIpCategory.REAL_ESTATE_RESERVES,
                        identifier = deed.deedIdentifier,
                        tokenStandard = null,
                        contractAddress = null,
                        valuationUsd = valuation,
                        impliedAnnualRevenueUsd = valuation / IpValuationEngine.DEFAULT_RISK_MULTIPLIER,
                        borrowingBaseUsd = valuation * IpValuationEngine.BORROWING_BASE_ADVANCE_RATE,
                        encumberedUsd = deed.considerationBorrowedUsd.toDouble(),
                        statusBadge = deed.category.uppercase(Locale.US),
                        explorerUrl = null,
                    )
                )
            }
        }

        val groups = listOf(
            BaseIpCategoryGroup(
                category = BaseIpCategory.ONCHAIN_CONTRACTS,
                assets = contractNodes,
                totalValuationUsd = contractNodes.sumOf { it.valuationUsd },
                totalBorrowingBaseUsd = contractNodes.sumOf { it.borrowingBaseUsd },
                totalEncumberedUsd = contractNodes.sumOf { it.encumberedUsd },
            ),
            BaseIpCategoryGroup(
                category = BaseIpCategory.PATENTS_ALGORITHMS,
                assets = patentNodes,
                totalValuationUsd = patentNodes.sumOf { it.valuationUsd },
                totalBorrowingBaseUsd = patentNodes.sumOf { it.borrowingBaseUsd },
                totalEncumberedUsd = patentNodes.sumOf { it.encumberedUsd },
            ),
            BaseIpCategoryGroup(
                category = BaseIpCategory.CREATIVE_CATALOG,
                assets = creativeNodes,
                totalValuationUsd = creativeNodes.sumOf { it.valuationUsd },
                totalBorrowingBaseUsd = creativeNodes.sumOf { it.borrowingBaseUsd },
                totalEncumberedUsd = creativeNodes.sumOf { it.encumberedUsd },
            ),
            BaseIpCategoryGroup(
                category = BaseIpCategory.REAL_ESTATE_RESERVES,
                assets = realAssetNodes,
                totalValuationUsd = realAssetNodes.sumOf { it.valuationUsd },
                totalBorrowingBaseUsd = realAssetNodes.sumOf { it.borrowingBaseUsd },
                totalEncumberedUsd = realAssetNodes.sumOf { it.encumberedUsd },
            ),
        )

        return BaseIpHierarchySnapshot(
            groups = groups,
            totalAssetCount = groups.sumOf { it.assets.size },
            totalValuationUsd = groups.sumOf { it.totalValuationUsd },
            totalBorrowingBaseUsd = groups.sumOf { it.totalBorrowingBaseUsd },
            totalEncumberedUsd = groups.sumOf { it.totalEncumberedUsd },
        )
    }
}

interface CollateralBackendClient {
    suspend fun authenticateBlockchainCollateral(
        backendBaseUrl: String,
        walletAddress: String,
        signatureHex: String,
        message: String,
        contractAddress: String,
        tokenId: String,
        standard: String,
    ): Result<RemoteAuthVerificationResult>

    suspend fun requestLendingWithdraw(
        backendBaseUrl: String,
        assetId: String,
        annualRevenueUsd: Double,
        riskMultiplier: Double,
        requestedAmountUsd: Double,
        destinationAccount: String,
        walletAddress: String,
    ): Result<RemoteWithdrawResult>
}

class HttpCollateralBackendClient : CollateralBackendClient {

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    override suspend fun authenticateBlockchainCollateral(
        backendBaseUrl: String,
        walletAddress: String,
        signatureHex: String,
        message: String,
        contractAddress: String,
        tokenId: String,
        standard: String,
    ): Result<RemoteAuthVerificationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(backendBaseUrl)
            val body = JSONObject().apply {
                put("walletAddress", walletAddress)
                put("signature", signatureHex)
                put("message", message)
                put("contractAddress", contractAddress)
                put("tokenId", tokenId)
                put("standard", standard)
            }
            val respJson = postJson("$cleanBase/api/v1/blockchain/auth", body)
            RemoteAuthVerificationResult(
                verified = respJson.optBoolean("verified", false),
                walletAddress = respJson.optString("walletAddress", walletAddress),
                tokenHolderVerified = respJson.optBoolean("tokenHolderVerified", false),
                contractAddress = respJson.optString("contractAddress", contractAddress),
                message = respJson.optString("message", "Authenticated via /api/v1/blockchain/auth"),
            )
        }
    }

    override suspend fun requestLendingWithdraw(
        backendBaseUrl: String,
        assetId: String,
        annualRevenueUsd: Double,
        riskMultiplier: Double,
        requestedAmountUsd: Double,
        destinationAccount: String,
        walletAddress: String,
    ): Result<RemoteWithdrawResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(backendBaseUrl)
            val body = JSONObject().apply {
                put("assetId", assetId)
                put("annualRevenueUsd", annualRevenueUsd)
                put("riskMultiplier", riskMultiplier)
                put("requestedAmountUsd", requestedAmountUsd)
                put("destinationAccount", destinationAccount)
                put("walletAddress", walletAddress)
            }
            val respJson = postJson("$cleanBase/api/v1/lending/withdraw", body)
            RemoteWithdrawResult(
                transactionId = respJson.getString("transactionId"),
                amountUsd = respJson.optDouble("amountUsd", requestedAmountUsd),
                remainingCreditUsd = respJson.optDouble("remainingCreditUsd", 0.0),
                railStatus = respJson.optString("railStatus", "SUBMITTED"),
            )
        }
    }

    private fun normalizeBaseUrl(rawUrl: String): String {
        val clean = rawUrl.trim().trimEnd('/')
        require(clean.startsWith("https://") || clean.startsWith("http://")) {
            "Configure your live Node.js Collateral Engine URL (https://...) before executing remote BaaS calls."
        }
        return clean
    }

    private fun postJson(url: String, payload: JSONObject): JSONObject {
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(mediaType))
            .addHeader("Accept", "application/json")
            .addHeader("X-Anika-Build", IpExchangeRuntimeConfig.SYSTEM_BUILD_ID)
            .build()
        okHttp.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(raw) }.getOrNull()
            if (!response.isSuccessful) {
                val errMsg = json?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: "Backend HTTP ${response.code}: $raw"
                throw IllegalStateException(errMsg)
            }
            return json ?: throw IllegalStateException("Unexpected non-JSON response from $url")
        }
    }
}
