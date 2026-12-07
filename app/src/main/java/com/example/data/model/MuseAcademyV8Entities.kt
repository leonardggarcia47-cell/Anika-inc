package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 15 Structured Corporate Knowledge Areas of Anika Inc.
 */
@Entity(tableName = "corporate_knowledge_nodes")
data class CorporateKnowledgeNodeEntity(
    @PrimaryKey
    val id: String,
    val area: String, // CORPORATE_IDENTITY, SUBSIDIARIES, PRODUCTS_SERVICES, TECH_INFRA, INTELLECTUAL_PROPERTY, SOFTWARE_APPS, CUSTOMER_ACQUISITION, MARKETING_DISTRIBUTION, REVENUE_STREAMS, OPERATING_EXPENSES, BUSINESS_PARTNERSHIPS, PRODUCT_DEVELOPMENT, SECURITY_COMPLIANCE, CORPORATE_STRATEGY, GROWTH_OPPORTUNITIES
    val title: String,
    val summary: String,
    val source: String,
    val verificationStatus: Int, // 0 to 6 Competency scale
    val responsibleDivision: String,
    val dependencies: String,
    val financialImplications: String,
    val operationalStatus: String, // ACTIVE, PROPOSED, IN_DEVELOPMENT, VERIFIED
    val relatedProjects: String,
    val timestampEpochMs: Long,
)

/**
 * Executive Curriculum Lessons across Levels 1 to 8.
 */
@Entity(tableName = "executive_curriculum_lessons")
data class ExecutiveCurriculumLessonEntity(
    @PrimaryKey
    val id: String,
    val level: Int, // 1 to 8
    val levelTitle: String,
    val topic: String,
    val learningObjectives: String,
    val practicalAssignment: String,
    val status: String, // NOT_STARTED, STUDYING, PRACTICING, COMPLETED, VERIFIED
    val competencyScore: Int, // 0 to 6
    val evidenceSummary: String,
    val completedAtEpochMs: Long,
)

/**
 * Financial Intelligence Metrics for Anika Inc (distinguishing actual, estimate, forecast, target).
 */
@Entity(tableName = "financial_intelligence_metrics")
data class FinancialIntelligenceMetricEntity(
    @PrimaryKey
    val id: String,
    val metricName: String,
    val metricCategory: String, // ACTUAL, ESTIMATE, FORECAST, TARGET
    val amountUsd: Double,
    val period: String, // e.g. "Q4 2026", "2026-12", "DEC-25-SPRINT"
    val notes: String,
    val evidenceSource: String,
    val updatedAtEpochMs: Long,
)

/**
 * Corporate Product Portfolio tracking stage from prototype to revenue-generating.
 */
@Entity(tableName = "corporate_product_portfolio")
data class CorporateProductPortfolioEntity(
    @PrimaryKey
    val id: String,
    val productName: String,
    val stage: String, // EXISTING, DEVELOPMENT, PROTOTYPE, PLANNED, RELEASED, REVENUE_GENERATING
    val customerProblem: String,
    val marketDemand: String,
    val techStack: String,
    val revenueModel: String,
    val monthlyRecurringRevenueUsd: Double,
    val customerCount: Int,
    val updatedAtEpochMs: Long,
)

/**
 * December 25, 2026 Acceleration Program Sprints & Milestones.
 */
@Entity(tableName = "sprint_milestones")
data class SprintMilestoneEntity(
    @PrimaryKey
    val id: String,
    val dateRange: String, // "Dec 5-7", "Dec 8-10", "Dec 11-13", "Dec 14-17", "Dec 18-21", "Dec 22-24", "Dec 25"
    val phaseTitle: String,
    val focusAreas: String,
    val deliverable: String,
    val status: String, // COMPLETED, IN_PROGRESS, SCHEDULED
    val verificationNotes: String,
    val epochMs: Long,
)
