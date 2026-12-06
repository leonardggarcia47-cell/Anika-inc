package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.musev6.autonomous.AutonomousCommandUiState
import com.example.musev6.autonomous.AutonomousTab
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Date

import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook

@Composable
fun MuseAutonomousCommandScreen(
    state: AutonomousCommandUiState,
    onSelectTab: (AutonomousTab) -> Unit,
    onCreateTask: (title: String, division: String, payload: String, level: Int) -> Unit,
    onAdvanceTask: (String) -> Unit = {},
    onApproveTask: (String) -> Unit = {},
    onResolveIncident: (String) -> Unit,
    onDismissMessages: () -> Unit,
    onOpenV6Center: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brandColors = LocalAnikaBrandColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.lastBannerMessage, state.lastErrorMessage) {
        state.lastBannerMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            onDismissMessages()
        }
        state.lastErrorMessage?.let {
            snackbarHostState.showSnackbar("Error: $it", duration = SnackbarDuration.Long)
            onDismissMessages()
        }
    }

    var taskTitleInput by remember { mutableStateOf("") }
    var taskDivisionInput by remember { mutableStateOf("ENGINEERING") }
    var taskPayloadInput by remember { mutableStateOf("") }
    var autonomyLevelInput by remember { mutableStateOf(3) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
        ) {
            // Header & Banner
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = null,
                            tint = brandColors.violet,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Meta Muse v6.3 Autonomous R&D",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = "Autonomous Intelligence, Research, Engineering & Self-Healing Engine",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onOpenV6Center,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("v6.0 Command")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Navigation Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AutonomousTab.values().forEach { tab ->
                    val isSelected = tab == state.activeTab
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectTab(tab) },
                        label = { Text(tab.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brandColors.violet,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tab Content
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                when (state.activeTab) {
                    AutonomousTab.DASHBOARD -> {
                        item {
                            AutonomousDashboardSummaryCard(
                                agentsCount = state.agents.size,
                                tasksCount = state.tasks.size,
                                incidentsCount = state.incidents.size,
                                auditCount = state.auditRecords.size,
                            )
                        }
                        item {
                            Text(
                                text = "Active Specialized AI Agents",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        items(state.agents) { agent ->
                            AutonomousAgentCard(agent)
                        }
                    }
                    AutonomousTab.AGENTS -> {
                        item {
                            Text(
                                text = "Autonomous AI Divisions & Workforce",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        items(state.agents) { agent ->
                            AutonomousAgentCard(agent)
                        }
                    }
                    AutonomousTab.TASKS -> {
                        item {
                            AutonomousTaskCreatorCard(
                                titleInput = taskTitleInput,
                                onTitleChange = { taskTitleInput = it },
                                divisionInput = taskDivisionInput,
                                onDivisionChange = { taskDivisionInput = it },
                                payloadInput = taskPayloadInput,
                                onPayloadChange = { taskPayloadInput = it },
                                autonomyLevel = autonomyLevelInput,
                                onLevelChange = { autonomyLevelInput = it },
                                onSubmit = {
                                    if (taskTitleInput.isNotBlank()) {
                                        onCreateTask(taskTitleInput, taskDivisionInput, taskPayloadInput, autonomyLevelInput)
                                        taskTitleInput = ""
                                        taskPayloadInput = ""
                                    }
                                },
                            )
                        }
                        item {
                            Text(
                                text = "Autonomous Task Execution Queue",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        items(state.tasks) { task ->
                            AutonomousTaskCard(
                                task = task,
                                onAdvance = { onAdvanceTask(task.id) },
                                onApprove = { onApproveTask(task.id) },
                            )
                        }
                    }
                    AutonomousTab.INCIDENTS -> {
                        item {
                            Text(
                                text = "Continuous System Health & Self-Healing",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        items(state.incidents) { inc ->
                            SystemIncidentCard(inc, onResolve = { onResolveIncident(inc.id) })
                        }
                    }
                    AutonomousTab.MEMORY -> {
                        item {
                            Text(
                                text = "Persistent Operational Memory & Learnings",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Retained cross-division architectural decisions, dependency records, and post-mortems.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(state.memoryRecords) { memory ->
                            OperationalMemoryCard(memory)
                        }
                    }
                    AutonomousTab.AUDIT -> {
                        item {
                            Text(
                                text = "Immutable Agent Execution & Audit Trail",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        items(state.auditRecords) { aud ->
                            AgentAuditCard(aud)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutonomousDashboardSummaryCard(
    agentsCount: Int,
    tasksCount: Int,
    incidentsCount: Int,
    auditCount: Int,
) {
    val brandColors = LocalAnikaBrandColors.current
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Ecosystem Autonomy Status",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = brandColors.violet,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MetricPill("Active Agents", agentsCount.toString(), Icons.Filled.Psychology)
                MetricPill("Total Tasks", tasksCount.toString(), Icons.Filled.DeveloperBoard)
                MetricPill("Incidents", incidentsCount.toString(), Icons.Filled.MonitorHeart)
                MetricPill("Audit Logs", auditCount.toString(), Icons.Filled.VerifiedUser)
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AutonomousAgentCard(agent: com.example.data.model.AutonomousAgentEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = agent.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (agent.status) {
                        "IDLE" -> Color(0xFFE0E0E0)
                        "WORKING" -> Color(0xFFE3F2FD)
                        else -> Color(0xFFFFEBEE)
                    },
                ) {
                    Text(
                        text = agent.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = when (agent.status) {
                            "IDLE" -> Color.DarkGray
                            "WORKING" -> Color(0xFF1565C0)
                            else -> Color(0xFFC62828)
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = agent.roleDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Division: ${agent.division}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Success Rate: ${(agent.successRate * 100).toInt()}% (${agent.tasksCompletedCount} tasks)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AutonomousTaskCard(
    task: com.example.data.model.AutonomousTaskEntity,
    onAdvance: () -> Unit,
    onApprove: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (task.status) {
                        "VERIFIED", "DEPLOYED" -> Color(0xFFE8F5E9)
                        "EXECUTING" -> Color(0xFFFFF8E1)
                        "PENDING_APPROVAL" -> Color(0xFFFFEBEE)
                        else -> Color(0xFFF5F5F5)
                    },
                ) {
                    Text(
                        text = task.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = when (task.status) {
                            "VERIFIED", "DEPLOYED" -> Color(0xFF2E7D32)
                            "EXECUTING" -> Color(0xFFF57F17)
                            "PENDING_APPROVAL" -> Color(0xFFC62828)
                            else -> Color.DarkGray
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = task.payload,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Verification: ${task.verificationEvidence}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Division: ${task.division} (Level ${task.autonomyLevel})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Agent: ${task.assignedAgentId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (task.status == "PENDING_APPROVAL") {
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Approve Level 4 Gate")
                    }
                } else if (task.status != "DEPLOYED") {
                    OutlinedButton(
                        onClick = onAdvance,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Advance Stage")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFE8F5E9),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Production Deployed & Monitored",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF2E7D32),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OperationalMemoryCard(memory: com.example.musev6.autonomous.OperationalMemoryEntry) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (memory.category) {
                        "COMPLETED_PROJECT" -> Color(0xFFE8F5E9)
                        "ARCHITECTURE_DECISION" -> Color(0xFFE3F2FD)
                        "FAILURE_RECORD" -> Color(0xFFFFEBEE)
                        else -> Color(0xFFEDE7F6)
                    },
                ) {
                    Text(
                        text = memory.category.replace("_", " "),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = when (memory.category) {
                            "COMPLETED_PROJECT" -> Color(0xFF2E7D32)
                            "ARCHITECTURE_DECISION" -> Color(0xFF1565C0)
                            "FAILURE_RECORD" -> Color(0xFFC62828)
                            else -> Color(0xFF6A1B9A)
                        },
                    )
                }
                Text(
                    text = Date(memory.timestampEpochMs).toString().take(19),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = memory.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = memory.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = "Key Learning & Resolution:",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = memory.resolutionOrKeyLearning,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun AutonomousTaskCreatorCard(
    titleInput: String,
    onTitleChange: (String) -> Unit,
    divisionInput: String,
    onDivisionChange: (String) -> Unit,
    payloadInput: String,
    onPayloadChange: (String) -> Unit,
    autonomyLevel: Int,
    onLevelChange: (Int) -> Unit,
    onSubmit: () -> Unit,
) {
    val brandColors = LocalAnikaBrandColors.current
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Dispatch New Autonomous Task",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = brandColors.violet,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = titleInput,
                onValueChange = onTitleChange,
                label = { Text("Task Title / Objective") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = payloadInput,
                onValueChange = onPayloadChange,
                label = { Text("Execution Instructions & Payload") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Autonomy Level: $autonomyLevel", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..4).forEach { lvl ->
                        FilterChip(
                            selected = autonomyLevel == lvl,
                            onClick = { onLevelChange(lvl) },
                            label = { Text("L$lvl") },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onSubmit,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = brandColors.violet),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Dispatch Autonomous Task")
            }
        }
    }
}

@Composable
private fun SystemIncidentCard(
    incident: com.example.data.model.SystemIncidentEntity,
    onResolve: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = incident.subsystem,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (incident.status == "RESOLVED") Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                ) {
                    Text(
                        text = incident.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (incident.status == "RESOLVED") Color(0xFF2E7D32) else Color(0xFFC62828),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = incident.description, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Recovery Evidence: ${incident.recoveryEvidence}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (incident.status != "RESOLVED") {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onResolve,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Execute Autonomous Self-Healing Repair")
                }
            }
        }
    }
}

@Composable
private fun AgentAuditCard(audit: com.example.data.model.AgentAuditRecordEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "[${audit.actionType}] Agent: ${audit.agentId}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = Date(audit.epochMs).toString().take(19),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = audit.summary, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
            Text(text = audit.verificationEvidence, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
