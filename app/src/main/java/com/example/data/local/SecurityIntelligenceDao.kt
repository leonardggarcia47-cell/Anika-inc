package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.ApiEndpointEntity
import com.example.data.model.ContractSecurityScanEntity
import com.example.data.model.SecurityAuditReportEntity
import com.example.data.model.SecurityVulnerabilityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SecurityIntelligenceDao {

    @Query("SELECT * FROM api_endpoints ORDER BY lastScannedEpochMs DESC")
    fun observeApiEndpoints(): Flow<List<ApiEndpointEntity>>

    @Query("SELECT * FROM api_endpoints")
    suspend fun getApiEndpointsOnce(): List<ApiEndpointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApiEndpoint(endpoint: ApiEndpointEntity)

    @Query("SELECT * FROM security_vulnerabilities ORDER BY detectedTimestampEpochMs DESC")
    fun observeVulnerabilities(): Flow<List<SecurityVulnerabilityEntity>>

    @Query("SELECT * FROM security_vulnerabilities")
    suspend fun getVulnerabilitiesOnce(): List<SecurityVulnerabilityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVulnerability(vulnerability: SecurityVulnerabilityEntity)

    @Query("SELECT * FROM contract_security_scans ORDER BY scanTimestampEpochMs DESC")
    fun observeContractScans(): Flow<List<ContractSecurityScanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContractScan(scan: ContractSecurityScanEntity)

    @Query("SELECT * FROM security_audit_reports ORDER BY createdAtEpochMs DESC")
    fun observeAuditReports(): Flow<List<SecurityAuditReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAuditReport(report: SecurityAuditReportEntity)
}
