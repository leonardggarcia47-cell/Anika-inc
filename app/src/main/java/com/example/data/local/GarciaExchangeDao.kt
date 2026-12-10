package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AgentCommsMessageEntity
import com.example.data.model.BuiltAgentToolEntity
import com.example.data.model.ExchangeAgentEntity
import com.example.data.model.ExchangeExecutionRecordEntity
import com.example.data.model.ExchangeSkillEntity
import com.example.data.model.LiveBaseAssetQuoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GarciaExchangeDao {

    @Query("SELECT * FROM garcia_live_base_assets ORDER BY holdingValueUsd DESC, symbol ASC")
    fun observeLiveBaseAssets(): Flow<List<LiveBaseAssetQuoteEntity>>

    @Query("SELECT * FROM garcia_live_base_assets ORDER BY holdingValueUsd DESC, symbol ASC")
    suspend fun getLiveBaseAssetsOnce(): List<LiveBaseAssetQuoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiveBaseAsset(asset: LiveBaseAssetQuoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiveBaseAssets(assets: List<LiveBaseAssetQuoteEntity>)

    @Query("SELECT * FROM garcia_exchange_agents ORDER BY updatedAtEpochMs DESC")
    fun observeExchangeAgents(): Flow<List<ExchangeAgentEntity>>

    @Query("SELECT * FROM garcia_exchange_agents ORDER BY updatedAtEpochMs DESC")
    suspend fun getExchangeAgentsOnce(): List<ExchangeAgentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExchangeAgent(agent: ExchangeAgentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExchangeAgents(agents: List<ExchangeAgentEntity>)

    @Query("SELECT * FROM garcia_exchange_skills ORDER BY updatedAtEpochMs DESC")
    fun observeExchangeSkills(): Flow<List<ExchangeSkillEntity>>

    @Query("SELECT * FROM garcia_exchange_skills ORDER BY updatedAtEpochMs DESC")
    suspend fun getExchangeSkillsOnce(): List<ExchangeSkillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExchangeSkill(skill: ExchangeSkillEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExchangeSkills(skills: List<ExchangeSkillEntity>)

    @Query("SELECT * FROM garcia_execution_records ORDER BY createdAtEpochMs DESC")
    fun observeExecutionRecords(): Flow<List<ExchangeExecutionRecordEntity>>

    @Query("SELECT * FROM garcia_execution_records ORDER BY createdAtEpochMs DESC")
    suspend fun getExecutionRecordsOnce(): List<ExchangeExecutionRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExecutionRecord(record: ExchangeExecutionRecordEntity)

    @Query("SELECT * FROM garcia_agent_comms ORDER BY createdAtEpochMs DESC LIMIT 120")
    fun observeAgentComms(): Flow<List<AgentCommsMessageEntity>>

    @Query("SELECT * FROM garcia_agent_comms ORDER BY createdAtEpochMs DESC LIMIT 120")
    suspend fun getAgentCommsOnce(): List<AgentCommsMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAgentCommsMessage(message: AgentCommsMessageEntity)

    @Query("SELECT * FROM garcia_built_tools ORDER BY updatedAtEpochMs DESC")
    fun observeBuiltTools(): Flow<List<BuiltAgentToolEntity>>

    @Query("SELECT * FROM garcia_built_tools ORDER BY updatedAtEpochMs DESC")
    suspend fun getBuiltToolsOnce(): List<BuiltAgentToolEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBuiltTool(tool: BuiltAgentToolEntity)
}
