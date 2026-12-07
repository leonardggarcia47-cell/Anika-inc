package com.example.nexus

import com.example.data.local.IpValuationDao
import com.example.data.model.IpAppraiserEngagementEntity
import com.example.data.model.IpValuationAssetEntity
import com.example.data.model.IpValuationMethodEntity
import com.example.data.model.IpValuationReportEntity
import com.example.data.model.IpValueCreationPlanEntity
import com.example.data.model.MarketComparableTransactionEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.util.UUID

enum class IpValuationTab(val title: String) {
    PORTFOLIO("IP Assets & Intake"),
    METHODS("Methods & Comparables"),
    AI_APPRAISER("AI Appraiser & Reports"),
    OWNER_CONTROL("Owner Value Control"),
    WORKBENCH("Value Creation & Experts"),
}

data class IpValuationUiState(
    val activeTab: IpValuationTab = IpValuationTab.PORTFOLIO,
    val ipAssets: List<IpValuationAssetEntity> = emptyList(),
    val selectedAssetId: String? = null,
    val valuationMethods: List<IpValuationMethodEntity> = emptyList(),
    val comparableTransactions: List<MarketComparableTransactionEntity> = emptyList(),
    val valueCreationPlans: List<IpValueCreationPlanEntity> = emptyList(),
    val appraiserEngagements: List<IpAppraiserEngagementEntity> = emptyList(),
    val valuationReports: List<IpValuationReportEntity> = emptyList(),
    val isAppraising: Boolean = false,
    val lastBannerMessage: String? = null,
    val lastErrorMessage: String? = null,
)

class UniversalIpValuationEngine(
    private val dao: IpValuationDao,
) {
    val ipAssetsFlow: Flow<List<IpValuationAssetEntity>> = dao.observeIpAssets()
    val valuationMethodsFlow: Flow<List<IpValuationMethodEntity>> = dao.observeAllValuationMethods()
    val comparableTransactionsFlow: Flow<List<MarketComparableTransactionEntity>> = dao.observeAllComparableTransactions()
    val valueCreationPlansFlow: Flow<List<IpValueCreationPlanEntity>> = dao.observeAllValueCreationPlans()
    val appraiserEngagementsFlow: Flow<List<IpAppraiserEngagementEntity>> = dao.observeAppraiserEngagements()
    val valuationReportsFlow: Flow<List<IpValuationReportEntity>> = dao.observeValuationReports()

    suspend fun ensureSeeded() {
        val assets = dao.getIpAssetsOnce()
        val now = System.currentTimeMillis()
        if (assets.isEmpty()) {
            val assetId1 = "ip-gsmc-catalog-1"
            val defaultAsset = IpValuationAssetEntity(
                id = assetId1,
                assetName = "Garcia Sounds Master Catalog #1 (432Hz) [TEST DATA]",
                ownerName = "Anika Inc / Leonard Garcia",
                ipCategory = "MUSIC",
                registrationId = "US-COPYRIGHT-REG-2026-GSMC1",
                ownerAssignedValueUsd = 1250000.0,
                askingPriceUsd = 1500000.0,
                aiIndicativeValueUsd = 1180000.0,
                incomeBasedEstimateUsd = 1220000.0,
                marketComparableEstimateUsd = 1150000.0,
                costBasedEstimateUsd = 420000.0,
                strategicValueUsd = 1850000.0,
                independentAppraisalValueUsd = null,
                collateralLtvValuationUsd = 750000.0,
                targetLicensingPriceUsd = 85000.0,
                minimumAcceptableSalePriceUsd = 1100000.0,
                evidenceNotes = "Sample test fixture representing Garcia Sounds master & publishing rights with 60% LTV collateral cap.",
                valuationStatus = "APPRAISED",
                isTestData = true,
                createdAtEpochMs = now - 86400_000L * 10,
            )
            dao.upsertIpAsset(defaultAsset)

            dao.upsertValuationMethod(
                IpValuationMethodEntity(
                    id = "meth-income-1",
                    assetId = assetId1,
                    methodType = "INCOME",
                    valuationAmountUsd = 1220000.0,
                    methodologySummary = "Discounted Cash Flow (DCF) over 10-year projected streaming & sync royalties at 8.5% discount rate (TEST DATA).",
                    confidenceScore = 0.92,
                    timestampEpochMs = now,
                )
            )
            dao.upsertValuationMethod(
                IpValuationMethodEntity(
                    id = "meth-market-1",
                    assetId = assetId1,
                    methodType = "MARKET",
                    valuationAmountUsd = 1150000.0,
                    methodologySummary = "Benchmarked against comparable independent music catalog sales (TEST DATA).",
                    confidenceScore = 0.88,
                    timestampEpochMs = now,
                )
            )
            dao.upsertComparableTransaction(
                MarketComparableTransactionEntity(
                    id = "comp-gsmc-01",
                    assetId = assetId1,
                    comparableAssetTitle = "Indie Electronic & Wellness Catalog Sale (28 Masters) [TEST DATA]",
                    ipCategory = "MUSIC",
                    transactionType = "CATALOG_SALE",
                    transactionPriceUsd = 1150000.0,
                    currency = "USD",
                    sourceName = "Sample Benchmark Fixture (Unverified Market Test Data)",
                    transactionDate = "2026-09-15",
                    adjustmentsApplied = "-5% for catalog age differential; +3% for sync readiness",
                    comparabilityLimitations = "Private market benchmark fixture; not an independent certified appraisal.",
                    isTestData = true,
                    createdAtEpochMs = now,
                )
            )
            dao.upsertValueCreationPlan(
                IpValueCreationPlanEntity(
                    id = "plan-sync-1",
                    assetId = assetId1,
                    strategyTitle = "Global Sync Licensing Expansion",
                    targetMetric = "Secure 25 major film/TV synchronization deals",
                    projectedValueIncreaseUsd = 350000.0,
                    status = "IN_PROGRESS",
                    updatedAtEpochMs = now,
                )
            )
            dao.upsertAppraiserEngagement(
                IpAppraiserEngagementEntity(
                    id = "eng-1",
                    assetId = assetId1,
                    appraiserName = "Valuation Specialists Group LLC (Directory Listing)",
                    specialization = "MUSIC_CATALOG",
                    engagementStatus = "PENDING",
                    reportDate = "Pending Verification",
                    deliverables = "Optional Independent Certified Music Catalog Valuation Report",
                    verifiedCredentials = false,
                )
            )
        }
    }

    suspend fun registerIpAsset(
        name: String,
        owner: String,
        category: String,
        regId: String,
        valueUsd: Double,
        askingUsd: Double,
        incomeEstimateUsd: Double = valueUsd * 0.92,
        marketEstimateUsd: Double = valueUsd * 0.88,
    ) {
        val asset = IpValuationAssetEntity(
            id = "ip-${System.currentTimeMillis()}",
            assetName = name.trim(),
            ownerName = owner.trim(),
            ipCategory = category.trim().uppercase(),
            registrationId = regId.trim(),
            ownerAssignedValueUsd = valueUsd,
            askingPriceUsd = askingUsd,
            aiIndicativeValueUsd = (incomeEstimateUsd + marketEstimateUsd) / 2.0,
            incomeBasedEstimateUsd = incomeEstimateUsd,
            marketComparableEstimateUsd = marketEstimateUsd,
            costBasedEstimateUsd = valueUsd * 0.35,
            strategicValueUsd = valueUsd * 1.25,
            independentAppraisalValueUsd = null,
            collateralLtvValuationUsd = minOf(valueUsd, incomeEstimateUsd) * 0.60,
            targetLicensingPriceUsd = valueUsd * 0.08,
            minimumAcceptableSalePriceUsd = askingUsd * 0.85,
            evidenceNotes = "Owner intake recorded; indicative estimates separated from independent certified appraisals.",
            valuationStatus = "INTAKE",
            isTestData = false,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertIpAsset(asset)
    }

    suspend fun addMarketComparableTransaction(
        assetId: String,
        title: String,
        category: String,
        transactionType: String,
        priceUsd: Double,
        sourceName: String,
        transactionDate: String,
        adjustments: String,
        limitations: String,
    ) {
        val record = MarketComparableTransactionEntity(
            id = "comp-${System.currentTimeMillis()}",
            assetId = assetId,
            comparableAssetTitle = title.trim(),
            ipCategory = category.trim().uppercase(),
            transactionType = transactionType.trim().uppercase(),
            transactionPriceUsd = priceUsd,
            currency = "USD",
            sourceName = sourceName.trim(),
            transactionDate = transactionDate.trim(),
            adjustmentsApplied = adjustments.trim(),
            comparabilityLimitations = limitations.trim(),
            isTestData = false,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertComparableTransaction(record)

        // Recalculate asset's market-comparable estimate without altering owner-assigned price
        val comparables = dao.getComparableTransactionsOnce().filter { it.assetId == assetId }
        val asset = dao.getIpAssetsOnce().find { it.id == assetId }
        if (asset != null && comparables.isNotEmpty()) {
            val avgMarket = comparables.map { it.transactionPriceUsd }.average()
            dao.upsertIpAsset(
                asset.copy(
                    marketComparableEstimateUsd = avgMarket,
                    aiIndicativeValueUsd = (asset.incomeBasedEstimateUsd + avgMarket) / 2.0,
                )
            )
        }
    }

    suspend fun updateOwnerValuation(
        assetId: String,
        newOwnerValue: Double,
        newAskingPrice: Double,
        newMinSalePrice: Double? = null,
        newTargetLicensingPrice: Double? = null,
    ) {
        val list = dao.getIpAssetsOnce()
        val target = list.find { it.id == assetId } ?: return
        dao.upsertIpAsset(
            target.copy(
                ownerAssignedValueUsd = newOwnerValue,
                askingPriceUsd = newAskingPrice,
                minimumAcceptableSalePriceUsd = newMinSalePrice ?: target.minimumAcceptableSalePriceUsd,
                targetLicensingPriceUsd = newTargetLicensingPrice ?: target.targetLicensingPriceUsd,
                valuationStatus = "LISTED",
            )
        )
    }

    suspend fun runAiAppraisal(assetId: String) {
        val list = dao.getIpAssetsOnce()
        val target = list.find { it.id == assetId } ?: return
        val comparables = dao.getComparableTransactionsOnce().filter { it.assetId == assetId }
        val marketEst = if (comparables.isNotEmpty()) {
            comparables.map { it.transactionPriceUsd }.average()
        } else {
            target.marketComparableEstimateUsd.takeIf { it > 0.0 } ?: (target.ownerAssignedValueUsd * 0.90)
        }
        val incomeEst = target.incomeBasedEstimateUsd.takeIf { it > 0.0 } ?: (target.ownerAssignedValueUsd * 0.96)
        val calculatedAi = (incomeEst * 0.60) + (marketEst * 0.40)

        // Never overwrite ownerAssignedValueUsd or askingPriceUsd
        dao.upsertIpAsset(
            target.copy(
                incomeBasedEstimateUsd = incomeEst,
                marketComparableEstimateUsd = marketEst,
                aiIndicativeValueUsd = calculatedAi,
                collateralLtvValuationUsd = minOf(target.ownerAssignedValueUsd, calculatedAi) * 0.60,
                valuationStatus = "APPRAISED",
            )
        )
    }

    suspend fun generateValuationReport(assetId: String, purpose: String = "Internal Valuation & Collateral Review"): IpValuationReportEntity? {
        val asset = dao.getIpAssetsOnce().find { it.id == assetId } ?: return null
        val json = JSONObject().apply {
            put("assetId", asset.id)
            put("assetName", asset.assetName)
            put("ownerName", asset.ownerName)
            put("ipCategory", asset.ipCategory)
            put("registrationId", asset.registrationId)
            put("valuationPurpose", purpose)
            put("ownerAssignedValueUsd", asset.ownerAssignedValueUsd)
            put("ownerApprovedAskingPriceUsd", asset.askingPriceUsd)
            put("incomeBasedEstimateUsd", asset.incomeBasedEstimateUsd)
            put("marketComparableEstimateUsd", asset.marketComparableEstimateUsd)
            put("costBasedEstimateUsd", asset.costBasedEstimateUsd)
            put("aiIndicativeValueUsd", asset.aiIndicativeValueUsd)
            put("strategicValueUsd", asset.strategicValueUsd)
            put("independentAppraisalValueUsd", asset.independentAppraisalValueUsd ?: JSONObject.NULL)
            put("collateralLtvScenarioUsd", asset.collateralLtvValuationUsd)
            put("disclaimer", "AI indicative estimates are analytical models only and do not constitute an independent certified appraisal.")
        }.toString(2)

        val report = IpValuationReportEntity(
            id = "rep-${UUID.randomUUID().toString().take(8)}",
            assetId = asset.id,
            assetName = asset.assetName,
            valuationPurpose = purpose,
            ownerAssignedValueUsd = asset.ownerAssignedValueUsd,
            askingPriceUsd = asset.askingPriceUsd,
            incomeBasedEstimateUsd = asset.incomeBasedEstimateUsd,
            marketComparableEstimateUsd = asset.marketComparableEstimateUsd,
            aiIndicativeValueUsd = asset.aiIndicativeValueUsd,
            independentAppraisalValueUsd = asset.independentAppraisalValueUsd,
            reportJson = json,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertValuationReport(report)
        return report
    }
}
