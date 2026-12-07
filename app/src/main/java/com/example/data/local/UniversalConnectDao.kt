package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AgentPaymentRecordEntity
import com.example.data.model.AgentTaskDelegationEntity
import com.example.data.model.NexusAuditLedgerEntity
import com.example.data.model.UniversalAgentEntity
import com.example.data.model.UniversalConnectionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UniversalConnectDao {

    @Query("SELECT * FROM universal_agents ORDER BY lastActiveEpochMs DESC")
    fun observeAgents(): Flow<List<UniversalAgentEntity>>

    @Query("SELECT * FROM universal_agents")
    suspend fun getAgentsOnce(): List<UniversalAgentEntity>

    @Query("SELECT * FROM universal_agents WHERE id = :id LIMIT 1")
    suspend fun getAgentById(id: String): UniversalAgentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgent(agent: UniversalAgentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgents(agents: List<UniversalAgentEntity>)

    @Query("SELECT * FROM universal_connections ORDER BY lastSyncEpochMs DESC")
    fun observeConnections(): Flow<List<UniversalConnectionEntity>>

    @Query("SELECT * FROM universal_connections")
    suspend fun getConnectionsOnce(): List<UniversalConnectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConnection(connection: UniversalConnectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConnections(connections: List<UniversalConnectionEntity>)

    @Query("SELECT * FROM agent_task_delegations ORDER BY createdAtEpochMs DESC")
    fun observeTaskDelegations(): Flow<List<AgentTaskDelegationEntity>>

    @Query("SELECT * FROM agent_task_delegations")
    suspend fun getTaskDelegationsOnce(): List<AgentTaskDelegationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskDelegation(delegation: AgentTaskDelegationEntity)

    @Query("SELECT * FROM agent_payment_records ORDER BY timestampEpochMs DESC")
    fun observePaymentRecords(): Flow<List<AgentPaymentRecordEntity>>

    @Query("SELECT * FROM agent_payment_records")
    suspend fun getPaymentRecordsOnce(): List<AgentPaymentRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPaymentRecord(record: AgentPaymentRecordEntity)

    @Query("SELECT * FROM nexus_audit_ledger ORDER BY epochMs DESC")
    fun observeAuditLedger(): Flow<List<NexusAuditLedgerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditRecord(record: NexusAuditLedgerEntity)

    @Query("SELECT COUNT(*) FROM universal_agents")
    suspend fun countAgents(): Int
}
