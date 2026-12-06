package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AgentAuditRecordEntity
import com.example.data.model.AutonomousAgentEntity
import com.example.data.model.AutonomousTaskEntity
import com.example.data.model.SystemIncidentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AutonomousV63Dao {

    @Query("SELECT * FROM autonomous_tasks ORDER BY createdAtEpochMs DESC")
    fun observeTasks(): Flow<List<AutonomousTaskEntity>>

    @Query("SELECT * FROM autonomous_tasks ORDER BY createdAtEpochMs DESC")
    suspend fun getTasksOnce(): List<AutonomousTaskEntity>

    @Query("SELECT * FROM autonomous_tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): AutonomousTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: AutonomousTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<AutonomousTaskEntity>)

    @Query("SELECT * FROM autonomous_agents")
    fun observeAgents(): Flow<List<AutonomousAgentEntity>>

    @Query("SELECT * FROM autonomous_agents")
    suspend fun getAgentsOnce(): List<AutonomousAgentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgent(agent: AutonomousAgentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgents(agents: List<AutonomousAgentEntity>)

    @Query("SELECT * FROM system_incidents ORDER BY detectedAtEpochMs DESC")
    fun observeIncidents(): Flow<List<SystemIncidentEntity>>

    @Query("SELECT * FROM system_incidents ORDER BY detectedAtEpochMs DESC")
    suspend fun getIncidentsOnce(): List<SystemIncidentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIncident(incident: SystemIncidentEntity)

    @Query("SELECT * FROM agent_audit_records ORDER BY epochMs DESC")
    fun observeAuditRecords(): Flow<List<AgentAuditRecordEntity>>

    @Query("SELECT * FROM agent_audit_records ORDER BY epochMs DESC")
    suspend fun getAuditRecordsOnce(): List<AgentAuditRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditRecord(record: AgentAuditRecordEntity)

    @Query("SELECT COUNT(*) FROM autonomous_tasks")
    suspend fun countTasks(): Int
}
