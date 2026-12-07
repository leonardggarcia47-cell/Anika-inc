package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * IP Valuation Asset domain model storing owner-assigned value, income-based estimate,
 * market-comparable estimate, cost-based estimate, strategic value, and independent appraisal values.
 * Distinctly separates owner-assigned pricing from AI indicative estimates and certified appraisals.
 */
@Entity(tableName = "ip_valuation_assets")
data class IpValuationAssetEntity(
    @PrimaryKey val id: String,
    val assetName: String,
    val ownerName: String,
    val ipCategory: String, // MUSIC, PATENT, TRADEMARK, SOFTWARE, FILM, BRAND
    val registrationId: String,
    val ownerAssignedValueUsd: Double,
    val askingPriceUsd: Double,
    val aiIndicativeValueUsd: Double,
    val incomeBasedEstimateUsd: Double = 0.0,
    val marketComparableEstimateUsd: Double = 0.0,
    val costBasedEstimateUsd: Double = 0.0,
    val strategicValueUsd: Double = 0.0,
    val independentAppraisalValueUsd: Double? = null,
    val collateralLtvValuationUsd: Double = 0.0,
    val targetLicensingPriceUsd: Double = 0.0,
    val minimumAcceptableSalePriceUsd: Double = 0.0,
    val evidenceNotes: String = "",
    val valuationStatus: String, // INTAKE, APPRAISED, VERIFIED, LISTED
    val isTestData: Boolean = false,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "ip_valuation_methods")
data class IpValuationMethodEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val methodType: String, // INCOME, MARKET, COST, STRATEGIC
    val valuationAmountUsd: Double,
    val methodologySummary: String,
    val confidenceScore: Double,
    val timestampEpochMs: Long,
)

/**
 * Market-comparable transaction records supporting the Market Approach to IP Valuation.
 */
@Entity(tableName = "market_comparable_transactions")
data class MarketComparableTransactionEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val comparableAssetTitle: String,
    val ipCategory: String,
    val transactionType: String, // CATALOG_SALE, LICENSING_DEAL, ROYALTY_BENCHMARK, PATENT_TRANSFER
    val transactionPriceUsd: Double,
    val currency: String = "USD",
    val sourceName: String,
    val transactionDate: String,
    val adjustmentsApplied: String,
    val comparabilityLimitations: String,
    val isTestData: Boolean = false,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "ip_value_creation_plans")
data class IpValueCreationPlanEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val strategyTitle: String,
    val targetMetric: String,
    val projectedValueIncreaseUsd: Double,
    val status: String, // PLANNED, IN_PROGRESS, COMPLETED
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "ip_appraiser_engagements")
data class IpAppraiserEngagementEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val appraiserName: String,
    val specialization: String, // MUSIC_CATALOG, SOFTWARE_PATENT, BRAND_VALUATION
    val engagementStatus: String, // PENDING, ENGAGED, COMPLETED
    val reportDate: String,
    val deliverables: String,
    val verifiedCredentials: Boolean,
)

/**
 * Structured Valuation Report snapshots generated from verified inputs and calculations.
 */
@Entity(tableName = "ip_valuation_reports")
data class IpValuationReportEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val assetName: String,
    val valuationPurpose: String,
    val ownerAssignedValueUsd: Double,
    val askingPriceUsd: Double,
    val incomeBasedEstimateUsd: Double,
    val marketComparableEstimateUsd: Double,
    val aiIndicativeValueUsd: Double,
    val independentAppraisalValueUsd: Double?,
    val reportJson: String,
    val createdAtEpochMs: Long,
)
