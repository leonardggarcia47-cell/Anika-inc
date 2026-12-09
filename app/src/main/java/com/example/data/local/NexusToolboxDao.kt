package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.NexusDeploymentRecordEntity
import com.example.data.model.NexusGasSponsorshipLedgerEntity
import com.example.data.model.NexusSecurityCheckEntity
import com.example.data.model.NexusWorkspaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NexusToolboxDao {
    @Query("SELECT * FROM nexus_toolbox_workspaces ORDER BY workspaceNumber ASC")
    fun observeWorkspaces(): Flow<List<NexusWorkspaceEntity>>

    @Query("SELECT * FROM nexus_toolbox_workspaces ORDER BY workspaceNumber ASC")
    suspend fun getWorkspacesOnce(): List<NexusWorkspaceEntity>

    @Query("SELECT * FROM nexus_toolbox_workspaces WHERE id = :workspaceId LIMIT 1")
    suspend fun getWorkspaceById(workspaceId: String): NexusWorkspaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkspace(workspace: NexusWorkspaceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkspaces(workspaces: List<NexusWorkspaceEntity>)

    @Query("SELECT * FROM nexus_security_checks ORDER BY createdAtEpochMs DESC")
    fun observeSecurityChecks(): Flow<List<NexusSecurityCheckEntity>>

    @Query("SELECT * FROM nexus_security_checks WHERE workspaceId = :workspaceId ORDER BY createdAtEpochMs DESC")
    suspend fun getSecurityChecksForWorkspaceOnce(workspaceId: String): List<NexusSecurityCheckEntity>

    @Query("DELETE FROM nexus_security_checks WHERE workspaceId = :workspaceId")
    suspend fun deleteSecurityChecksForWorkspace(workspaceId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSecurityChecks(checks: List<NexusSecurityCheckEntity>)

    @Query("SELECT * FROM nexus_deployment_records ORDER BY createdAtEpochMs DESC")
    fun observeDeployments(): Flow<List<NexusDeploymentRecordEntity>>

    @Query("SELECT * FROM nexus_deployment_records ORDER BY createdAtEpochMs DESC")
    suspend fun getDeploymentsOnce(): List<NexusDeploymentRecordEntity>

    @Query("SELECT * FROM nexus_deployment_records WHERE id = :deploymentId LIMIT 1")
    suspend fun getDeploymentById(deploymentId: String): NexusDeploymentRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeployment(record: NexusDeploymentRecordEntity)

    @Query("SELECT * FROM nexus_gas_sponsorship_ledger ORDER BY createdAtEpochMs DESC")
    fun observeGasLedger(): Flow<List<NexusGasSponsorshipLedgerEntity>>

    @Query("SELECT * FROM nexus_gas_sponsorship_ledger ORDER BY createdAtEpochMs DESC")
    suspend fun getGasLedgerOnce(): List<NexusGasSponsorshipLedgerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGasLedgerEntry(entry: NexusGasSponsorshipLedgerEntity)
}
