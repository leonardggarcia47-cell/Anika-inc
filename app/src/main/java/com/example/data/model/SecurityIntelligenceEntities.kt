package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "api_endpoints")
data class ApiEndpointEntity(
    @PrimaryKey val id: String,
    val endpointName: String,
    val method: String, // GET, POST, PUT, DELETE
    val url: String,
    val authRequired: Boolean,
    val rateLimitPerMin: Int,
    val status: String, // SECURE, VULNERABLE, UNTESTED
    val lastScannedEpochMs: Long,
)

@Entity(tableName = "security_vulnerabilities")
data class SecurityVulnerabilityEntity(
    @PrimaryKey val id: String,
    val vulnerabilityTitle: String,
    val severity: String, // LOW, MEDIUM, HIGH, CRITICAL
    val category: String, // BOLA, INJECTION, AUTH_BYPASS, RATE_LIMIT, SMART_CONTRACT_STATIC
    val description: String,
    val remediationProposal: String,
    val status: String, // OPEN, MITIGATED, VERIFIED
    val detectedTimestampEpochMs: Long,
)

@Entity(tableName = "contract_security_scans")
data class ContractSecurityScanEntity(
    @PrimaryKey val id: String,
    val contractName: String,
    val toolName: String, // Slither, Mythril, Echidna, Foundry, Tenderly
    val status: String, // PASSED, WARNINGS_FOUND, VULNERABLE
    val findingsSummary: String,
    val scanTimestampEpochMs: Long,
)

@Entity(tableName = "security_audit_reports")
data class SecurityAuditReportEntity(
    @PrimaryKey val id: String,
    val reportTitle: String,
    val auditorAgent: String, // ANIKA SENTINEL, ANIKA AUDITOR, ChatGPT, Gemini
    val summary: String,
    val evidenceHash: String,
    val createdAtEpochMs: Long,
)
