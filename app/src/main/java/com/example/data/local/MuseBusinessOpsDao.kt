package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.AccountingLedgerTransactionEntity
import com.example.data.model.BusinessContractEntity
import com.example.data.model.BusinessMasterRecordEntity
import com.example.data.model.BusinessOpsAuditEntity
import com.example.data.model.BusinessToolRegistryEntity
import com.example.data.model.BusinessWorkflowRunEntity
import com.example.data.model.ContinuityRecoveryPlanEntity
import com.example.data.model.CorporateFormationFilingEntity
import com.example.data.model.EnterpriseRbacPolicyEntity
import com.example.data.model.ExternalServiceOrderEntity
import com.example.data.model.SecurityAuthorizationGateEntity
import com.example.data.model.SecurityIncidentV4Entity
import kotlinx.coroutines.flow.Flow

@Dao
interface MuseBusinessOpsDao {

    @Query("SELECT * FROM biz_tools ORDER BY sectionNumber ASC, toolOrderInSection ASC")
    fun observeAllTools(): Flow<List<BusinessToolRegistryEntity>>

    @Query("SELECT * FROM biz_tools ORDER BY sectionNumber ASC, toolOrderInSection ASC")
    suspend fun getAllToolsSnapshot(): List<BusinessToolRegistryEntity>

    @Query("SELECT * FROM biz_tools WHERE toolId = :toolId LIMIT 1")
    suspend fun getToolById(toolId: String): BusinessToolRegistryEntity?

    @Query("SELECT COUNT(*) FROM biz_tools")
    suspend fun getToolCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTool(tool: BusinessToolRegistryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTools(tools: List<BusinessToolRegistryEntity>)

    @Query("SELECT * FROM biz_master_records ORDER BY updatedAtEpochMs DESC")
    fun observeAllMasterRecords(): Flow<List<BusinessMasterRecordEntity>>

    @Query("SELECT * FROM biz_master_records ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllMasterRecordsSnapshot(): List<BusinessMasterRecordEntity>

    @Query("SELECT * FROM biz_master_records WHERE recordId = :recordId LIMIT 1")
    suspend fun getMasterRecordById(recordId: String): BusinessMasterRecordEntity?

    @Query("SELECT COUNT(*) FROM biz_master_records")
    suspend fun getMasterRecordCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMasterRecord(record: BusinessMasterRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMasterRecords(records: List<BusinessMasterRecordEntity>)

    @Query("SELECT * FROM biz_formation_filings ORDER BY updatedAtEpochMs DESC")
    fun observeAllFilings(): Flow<List<CorporateFormationFilingEntity>>

    @Query("SELECT * FROM biz_formation_filings ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllFilingsSnapshot(): List<CorporateFormationFilingEntity>

    @Query("SELECT * FROM biz_formation_filings WHERE filingId = :filingId LIMIT 1")
    suspend fun getFilingById(filingId: String): CorporateFormationFilingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFiling(filing: CorporateFormationFilingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFilings(filings: List<CorporateFormationFilingEntity>)

    @Query("SELECT * FROM biz_contracts ORDER BY updatedAtEpochMs DESC")
    fun observeAllContracts(): Flow<List<BusinessContractEntity>>

    @Query("SELECT * FROM biz_contracts ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllContractsSnapshot(): List<BusinessContractEntity>

    @Query("SELECT * FROM biz_contracts WHERE contractId = :contractId LIMIT 1")
    suspend fun getContractById(contractId: String): BusinessContractEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContract(contract: BusinessContractEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContracts(contracts: List<BusinessContractEntity>)

    @Query("SELECT * FROM biz_accounting_entries ORDER BY createdAtEpochMs DESC")
    fun observeAllAccountingEntries(): Flow<List<AccountingLedgerTransactionEntity>>

    @Query("SELECT * FROM biz_accounting_entries ORDER BY createdAtEpochMs DESC")
    suspend fun getAllAccountingEntriesSnapshot(): List<AccountingLedgerTransactionEntity>

    @Query("SELECT * FROM biz_accounting_entries WHERE entryId = :entryId LIMIT 1")
    suspend fun getAccountingEntryById(entryId: String): AccountingLedgerTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccountingEntry(entry: AccountingLedgerTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccountingEntries(entries: List<AccountingLedgerTransactionEntity>)

    @Query("SELECT * FROM biz_workflow_runs ORDER BY updatedAtEpochMs DESC")
    fun observeAllWorkflows(): Flow<List<BusinessWorkflowRunEntity>>

    @Query("SELECT * FROM biz_workflow_runs ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllWorkflowsSnapshot(): List<BusinessWorkflowRunEntity>

    @Query("SELECT * FROM biz_workflow_runs WHERE workflowId = :workflowId LIMIT 1")
    suspend fun getWorkflowById(workflowId: String): BusinessWorkflowRunEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkflow(workflow: BusinessWorkflowRunEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkflows(workflows: List<BusinessWorkflowRunEntity>)

    @Query("SELECT * FROM biz_external_service_orders ORDER BY updatedAtEpochMs DESC")
    fun observeAllExternalServiceOrders(): Flow<List<ExternalServiceOrderEntity>>

    @Query("SELECT * FROM biz_external_service_orders ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllExternalServiceOrdersSnapshot(): List<ExternalServiceOrderEntity>

    @Query("SELECT * FROM biz_external_service_orders WHERE orderId = :orderId LIMIT 1")
    suspend fun getExternalServiceOrderById(orderId: String): ExternalServiceOrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExternalServiceOrder(order: ExternalServiceOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExternalServiceOrders(orders: List<ExternalServiceOrderEntity>)

    @Query("SELECT * FROM biz_audit_events ORDER BY epochMs DESC LIMIT 200")
    fun observeRecentAuditEvents(): Flow<List<BusinessOpsAuditEntity>>

    @Query("SELECT * FROM biz_audit_events ORDER BY epochMs DESC")
    suspend fun getAllAuditEventsSnapshot(): List<BusinessOpsAuditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditEvent(event: BusinessOpsAuditEntity)

    // --- Section 43: Enterprise Security, RBAC, High-Risk Gates, Incident Response & Continuity ---

    @Query("SELECT * FROM biz_rbac_policies ORDER BY updatedAtEpochMs DESC")
    fun observeAllRbacPolicies(): Flow<List<EnterpriseRbacPolicyEntity>>

    @Query("SELECT * FROM biz_rbac_policies ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllRbacPoliciesSnapshot(): List<EnterpriseRbacPolicyEntity>

    @Query("SELECT * FROM biz_rbac_policies WHERE principalId = :principalId LIMIT 1")
    suspend fun getRbacPolicyById(principalId: String): EnterpriseRbacPolicyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRbacPolicy(policy: EnterpriseRbacPolicyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRbacPolicies(policies: List<EnterpriseRbacPolicyEntity>)

    @Query("SELECT * FROM biz_security_gates ORDER BY updatedAtEpochMs DESC")
    fun observeAllSecurityGates(): Flow<List<SecurityAuthorizationGateEntity>>

    @Query("SELECT * FROM biz_security_gates ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllSecurityGatesSnapshot(): List<SecurityAuthorizationGateEntity>

    @Query("SELECT * FROM biz_security_gates WHERE gateId = :gateId LIMIT 1")
    suspend fun getSecurityGateById(gateId: String): SecurityAuthorizationGateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSecurityGate(gate: SecurityAuthorizationGateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSecurityGates(gates: List<SecurityAuthorizationGateEntity>)

    @Query("SELECT * FROM biz_security_incidents_v4 ORDER BY updatedAtEpochMs DESC")
    fun observeAllSecurityIncidentsV4(): Flow<List<SecurityIncidentV4Entity>>

    @Query("SELECT * FROM biz_security_incidents_v4 ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllSecurityIncidentsV4Snapshot(): List<SecurityIncidentV4Entity>

    @Query("SELECT * FROM biz_security_incidents_v4 WHERE incidentId = :incidentId LIMIT 1")
    suspend fun getSecurityIncidentV4ById(incidentId: String): SecurityIncidentV4Entity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSecurityIncidentV4(incident: SecurityIncidentV4Entity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSecurityIncidentsV4(incidents: List<SecurityIncidentV4Entity>)

    @Query("SELECT * FROM biz_continuity_plans ORDER BY criticalityTier ASC, rtoMinutes ASC")
    fun observeAllContinuityPlans(): Flow<List<ContinuityRecoveryPlanEntity>>

    @Query("SELECT * FROM biz_continuity_plans ORDER BY criticalityTier ASC, rtoMinutes ASC")
    suspend fun getAllContinuityPlansSnapshot(): List<ContinuityRecoveryPlanEntity>

    @Query("SELECT * FROM biz_continuity_plans WHERE planId = :planId LIMIT 1")
    suspend fun getContinuityPlanById(planId: String): ContinuityRecoveryPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContinuityPlan(plan: ContinuityRecoveryPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContinuityPlans(plans: List<ContinuityRecoveryPlanEntity>)
}
