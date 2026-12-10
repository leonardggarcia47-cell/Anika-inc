package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AgentDevCapabilityEntity
import com.example.data.model.AgentDevTaskEntity
import com.example.data.model.BaseBroadcastAssetItemEntity
import com.example.data.model.BaseBroadcastBatchEntity
import com.example.data.model.DevBuildTestReportEntity
import com.example.data.model.DevRepoCommitEntity
import com.example.data.model.DevToolRegistryEntity
import com.example.data.model.DevWorkspaceFileEntity
import com.example.data.model.SmartContractArtifactEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AiDevPlatformDao {

    // 1. Workspace Files
    @Query("SELECT * FROM ai_dev_workspace_files ORDER BY updatedAtEpochMs DESC")
    fun observeWorkspaceFiles(): Flow<List<DevWorkspaceFileEntity>>

    @Query("SELECT * FROM ai_dev_workspace_files ORDER BY relativePath ASC")
    suspend fun getWorkspaceFilesOnce(): List<DevWorkspaceFileEntity>

    @Query("SELECT * FROM ai_dev_workspace_files WHERE relativePath = :path LIMIT 1")
    suspend fun getWorkspaceFileByPath(path: String): DevWorkspaceFileEntity?

    @Query("SELECT * FROM ai_dev_workspace_files WHERE id = :id LIMIT 1")
    suspend fun getWorkspaceFileById(id: String): DevWorkspaceFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkspaceFile(file: DevWorkspaceFileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkspaceFiles(files: List<DevWorkspaceFileEntity>)

    // 2. Repo Commits / Branches / Releases
    @Query("SELECT * FROM ai_dev_repo_history ORDER BY createdAtEpochMs DESC")
    fun observeRepoHistory(): Flow<List<DevRepoCommitEntity>>

    @Query("SELECT * FROM ai_dev_repo_history ORDER BY createdAtEpochMs DESC")
    suspend fun getRepoHistoryOnce(): List<DevRepoCommitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRepoCommit(commit: DevRepoCommitEntity)

    // 3. Tool Registry (31 built-in ai_* tools + agent-built tools)
    @Query("SELECT * FROM ai_dev_tool_registry ORDER BY isCustomCreated DESC, category ASC, toolId ASC")
    fun observeDevTools(): Flow<List<DevToolRegistryEntity>>

    @Query("SELECT * FROM ai_dev_tool_registry ORDER BY category ASC, toolId ASC")
    suspend fun getDevToolsOnce(): List<DevToolRegistryEntity>

    @Query("SELECT * FROM ai_dev_tool_registry WHERE toolId = :toolId LIMIT 1")
    suspend fun getDevToolById(toolId: String): DevToolRegistryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevTool(tool: DevToolRegistryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevTools(tools: List<DevToolRegistryEntity>)

    // 4. Build & Test Reports
    @Query("SELECT * FROM ai_dev_build_reports ORDER BY createdAtEpochMs DESC")
    fun observeBuildReports(): Flow<List<DevBuildTestReportEntity>>

    @Query("SELECT * FROM ai_dev_build_reports ORDER BY createdAtEpochMs DESC")
    suspend fun getBuildReportsOnce(): List<DevBuildTestReportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBuildReport(report: DevBuildTestReportEntity)

    // 5. Smart Contract Artifacts & 11-Gate Testing Lab Results
    @Query("SELECT * FROM ai_dev_smart_contracts ORDER BY updatedAtEpochMs DESC")
    fun observeSmartContracts(): Flow<List<SmartContractArtifactEntity>>

    @Query("SELECT * FROM ai_dev_smart_contracts ORDER BY updatedAtEpochMs DESC")
    suspend fun getSmartContractsOnce(): List<SmartContractArtifactEntity>

    @Query("SELECT * FROM ai_dev_smart_contracts WHERE id = :id LIMIT 1")
    suspend fun getSmartContractById(id: String): SmartContractArtifactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSmartContract(contract: SmartContractArtifactEntity)

    // 6. Base Broadcast Batches & Individual Assets
    @Query("SELECT * FROM ai_dev_broadcast_batches ORDER BY createdAtEpochMs DESC")
    fun observeBroadcastBatches(): Flow<List<BaseBroadcastBatchEntity>>

    @Query("SELECT * FROM ai_dev_broadcast_batches ORDER BY createdAtEpochMs DESC")
    suspend fun getBroadcastBatchesOnce(): List<BaseBroadcastBatchEntity>

    @Query("SELECT * FROM ai_dev_broadcast_batches WHERE id = :batchId LIMIT 1")
    suspend fun getBroadcastBatchById(batchId: String): BaseBroadcastBatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBroadcastBatch(batch: BaseBroadcastBatchEntity)

    @Query("SELECT * FROM ai_dev_broadcast_items ORDER BY updatedAtEpochMs DESC")
    fun observeBroadcastItems(): Flow<List<BaseBroadcastAssetItemEntity>>

    @Query("SELECT * FROM ai_dev_broadcast_items WHERE batchId = :batchId ORDER BY updatedAtEpochMs ASC")
    suspend fun getBroadcastItemsForBatchOnce(batchId: String): List<BaseBroadcastAssetItemEntity>

    @Query("SELECT * FROM ai_dev_broadcast_items")
    suspend fun getAllBroadcastItemsOnce(): List<BaseBroadcastAssetItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBroadcastItems(items: List<BaseBroadcastAssetItemEntity>)

    // 7. Agent Profiles (7 Named Agents)
    @Query("SELECT * FROM ai_dev_agent_profiles ORDER BY id ASC")
    fun observeAgentProfiles(): Flow<List<AgentDevCapabilityEntity>>

    @Query("SELECT * FROM ai_dev_agent_profiles ORDER BY id ASC")
    suspend fun getAgentProfilesOnce(): List<AgentDevCapabilityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgentProfile(profile: AgentDevCapabilityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgentProfiles(profiles: List<AgentDevCapabilityEntity>)

    // 8. 12-Step Engineering Cycle Tasks
    @Query("SELECT * FROM ai_dev_agent_tasks ORDER BY updatedAtEpochMs DESC")
    fun observeAgentTasks(): Flow<List<AgentDevTaskEntity>>

    @Query("SELECT * FROM ai_dev_agent_tasks ORDER BY updatedAtEpochMs DESC")
    suspend fun getAgentTasksOnce(): List<AgentDevTaskEntity>

    @Query("SELECT * FROM ai_dev_agent_tasks WHERE id = :taskId LIMIT 1")
    suspend fun getAgentTaskById(taskId: String): AgentDevTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgentTask(task: AgentDevTaskEntity)
}
