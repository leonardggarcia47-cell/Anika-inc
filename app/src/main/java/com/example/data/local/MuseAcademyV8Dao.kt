package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.CorporateKnowledgeNodeEntity
import com.example.data.model.CorporateProductPortfolioEntity
import com.example.data.model.ExecutiveCurriculumLessonEntity
import com.example.data.model.FinancialIntelligenceMetricEntity
import com.example.data.model.SprintMilestoneEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MuseAcademyV8Dao {

    // --- Corporate Knowledge Base ---
    @Query("SELECT * FROM corporate_knowledge_nodes ORDER BY verificationStatus DESC, timestampEpochMs DESC")
    fun observeKnowledgeNodes(): Flow<List<CorporateKnowledgeNodeEntity>>

    @Query("SELECT * FROM corporate_knowledge_nodes WHERE area = :area ORDER BY timestampEpochMs DESC")
    fun observeKnowledgeNodesByArea(area: String): Flow<List<CorporateKnowledgeNodeEntity>>

    @Query("SELECT * FROM corporate_knowledge_nodes")
    suspend fun getKnowledgeNodesOnce(): List<CorporateKnowledgeNodeEntity>

    @Query("SELECT * FROM corporate_knowledge_nodes WHERE id = :id LIMIT 1")
    suspend fun getKnowledgeNodeById(id: String): CorporateKnowledgeNodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKnowledgeNodes(nodes: List<CorporateKnowledgeNodeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKnowledgeNode(node: CorporateKnowledgeNodeEntity)

    // --- Executive Curriculum Lessons ---
    @Query("SELECT * FROM executive_curriculum_lessons ORDER BY level ASC, id ASC")
    fun observeLessons(): Flow<List<ExecutiveCurriculumLessonEntity>>

    @Query("SELECT * FROM executive_curriculum_lessons WHERE level = :level ORDER BY id ASC")
    fun observeLessonsByLevel(level: Int): Flow<List<ExecutiveCurriculumLessonEntity>>

    @Query("SELECT * FROM executive_curriculum_lessons")
    suspend fun getLessonsOnce(): List<ExecutiveCurriculumLessonEntity>

    @Query("SELECT * FROM executive_curriculum_lessons WHERE id = :id LIMIT 1")
    suspend fun getLessonById(id: String): ExecutiveCurriculumLessonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessons(lessons: List<ExecutiveCurriculumLessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLesson(lesson: ExecutiveCurriculumLessonEntity)

    // --- Financial Intelligence Metrics ---
    @Query("SELECT * FROM financial_intelligence_metrics ORDER BY metricCategory ASC, metricName ASC")
    fun observeFinancialMetrics(): Flow<List<FinancialIntelligenceMetricEntity>>

    @Query("SELECT * FROM financial_intelligence_metrics")
    suspend fun getFinancialMetricsOnce(): List<FinancialIntelligenceMetricEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFinancialMetrics(metrics: List<FinancialIntelligenceMetricEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFinancialMetric(metric: FinancialIntelligenceMetricEntity)

    // --- Corporate Product Portfolio ---
    @Query("SELECT * FROM corporate_product_portfolio ORDER BY monthlyRecurringRevenueUsd DESC, updatedAtEpochMs DESC")
    fun observeProducts(): Flow<List<CorporateProductPortfolioEntity>>

    @Query("SELECT * FROM corporate_product_portfolio")
    suspend fun getProductsOnce(): List<CorporateProductPortfolioEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProducts(products: List<CorporateProductPortfolioEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: CorporateProductPortfolioEntity)

    // --- Sprint Milestones (Dec 25 Acceleration) ---
    @Query("SELECT * FROM sprint_milestones ORDER BY epochMs ASC")
    fun observeSprintMilestones(): Flow<List<SprintMilestoneEntity>>

    @Query("SELECT * FROM sprint_milestones")
    suspend fun getSprintMilestonesOnce(): List<SprintMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSprintMilestones(milestones: List<SprintMilestoneEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSprintMilestone(milestone: SprintMilestoneEntity)
}
