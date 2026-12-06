package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "autonomous_tasks")
data class AutonomousTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val division: String, // RESEARCH, ARCHITECTURE, ENGINEERING, QA, SECURITY, OPERATIONS, SOCIAL
    val autonomyLevel: Int, // 1 (Observe), 2 (Prepare), 3 (Execute), 4 (Controlled Autonomy)
    val status: String, // DISCOVERED, RESEARCHING, PLANNED, PENDING_APPROVAL, EXECUTING, TESTING, VERIFIED, DEPLOYED, FAILED
    val priority: String, // HIGH, NORMAL, LOW
    val payload: String,
    val assignedAgentId: String,
    val verificationEvidence: String,
    val requiresApproval: Boolean,
    val createdAtEpochMs: Long,
    val completedAtEpochMs: Long,
)

@Entity(tableName = "autonomous_agents")
data class AutonomousAgentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val division: String,
    val roleDescription: String,
    val status: String, // IDLE, WORKING, VALIDATING, ERROR
    val activeTaskId: String?,
    val tasksCompletedCount: Int,
    val successRate: Double,
    val lastUpdatedEpochMs: Long,
)

@Entity(tableName = "system_incidents")
data class SystemIncidentEntity(
    @PrimaryKey val id: String,
    val subsystem: String,
    val severity: String, // INFO, WARNING, CRITICAL
    val description: String,
    val status: String, // DETECTED, INVESTIGATING, REPAIR_PROPOSED, RESOLVED
    val recoveryEvidence: String,
    val detectedAtEpochMs: Long,
    val resolvedAtEpochMs: Long,
)

@Entity(tableName = "agent_audit_records")
data class AgentAuditRecordEntity(
    @PrimaryKey val id: String,
    val agentId: String,
    val taskId: String,
    val actionType: String,
    val summary: String,
    val verificationEvidence: String,
    val epochMs: Long,
)
