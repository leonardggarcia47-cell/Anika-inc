package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.musev6.MuseAuditEvent
import com.example.musev6.MuseCommandCenterSectionItem
import com.example.musev6.MuseCommandCenterTab
import com.example.musev6.MuseDataFabricConnector
import com.example.musev6.MuseEngineeringAgentSpec
import com.example.musev6.MuseEngineeringPipelineJob
import com.example.musev6.MuseGeneratedArchitectureBlueprint
import com.example.musev6.MuseImplementationStatus
import com.example.musev6.MuseIntelligenceLayerSpec
import com.example.musev6.MusePendingApprovalGate
import com.example.musev6.MusePermissionTier
import com.example.musev6.MuseToolDescriptor
import com.example.musev6.MuseV6CommandCenterUiState
import com.example.musev6.MuseWorkflowStage
import com.example.ui.theme.LocalAnikaBrandColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MuseV6CommandCenterScreen(
    state: MuseV6CommandCenterUiState,
    onSelectTab: (MuseCommandCenterTab) -> Unit,
    onUpdateObjective: (String) -> Unit,
    onRunArchitectureGenerator: (String?) -> Unit,
    onDismissError: () -> Unit,
    onExecuteTool: (String) -> Unit,
    onToggleToolEnabled: (String) -> Unit,
    onFilterToolStatus: (MuseImplementationStatus?) -> Unit,
    onUpdateToolSearch: (String) -> Unit,
    onApproveGate: (String) -> Unit,
    onCreatePipelineJob: (String, String) -> Unit,
    onApprovePipelineGate: (String) -> Unit,
    onAdvancePipelineJob: (String) -> Unit,
    onNavigateRoute: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var newJobTitle by remember { mutableStateOf("") }
    var newJobDomain by remember { mutableStateOf("Autonomous Platform Core") }

    val filteredTools = remember(state.toolRegistry, state.toolStatusFilter, state.toolSearchQuery) {
        state.toolRegistry.filter { tool ->
            val matchesStatus = state.toolStatusFilter == null || state.toolStatusFilter in tool.statuses
            val q = state.toolSearchQuery.trim()
            val matchesQuery = q.isBlank() ||
                tool.toolId.contains(q, ignoreCase = true) ||
                tool.name.contains(q, ignoreCase = true) ||
                tool.category.contains(q, ignoreCase = true)
            matchesStatus && matchesQuery
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("muse_v6_command_center_screen"),
    ) {
        val maxContentWidth = if (maxWidth >= 840.dp) 960.dp else maxWidth

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxContentWidth)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MuseCommandCenterTab.entries.forEach { tab ->
                    FilterChip(
                        selected = state.activeTab == tab,
                        onClick = { onSelectTab(tab) },
                        label = { Text(tab.label, maxLines = 1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("muse_v6_tab_${tab.name.lowercase()}"),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("muse_v6_command_center_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            item(key = "mv6_header") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = maxContentWidth)
                        .testTag("muse_v6_header_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ANIKA INC • META MUSE v6.0",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Command Center 2.0 & Architecture Studio",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Badge(containerColor = brand.violetContainer) {
                                Text(
                                    text = "v5.1 -> v6.0",
                                    color = brand.violet,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Text(
                            text = "Owner-governed AI intelligence, 11 engineering agents, 10-stage approval pipeline, Universal Data Fabric, and live muse.architecture.generator. Section 15 truthfulness strictly separates local IMPLEMENTED/TESTED tools from PLANNED/UNCONNECTED cloud clusters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            InventoryStatPill("Implemented", "${state.inventorySnapshot.implementedCount}", brand.emerald)
                            InventoryStatPill("Tested", "${state.inventorySnapshot.testedCount}", brand.cyan)
                            InventoryStatPill("Planned/Unconn.", "${state.inventorySnapshot.plannedOrUnconnectedCount}", brand.amber)
                            InventoryStatPill("Agents", "${state.engineeringAgents.size}", brand.violet)
                            InventoryStatPill("Room Audit", "${state.inventorySnapshot.ledgerEntriesCount}", MaterialTheme.colorScheme.primary)
                        }

                        OutlinedButton(
                            onClick = { onNavigateRoute("muse_business_v4") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("muse_v6_open_business_v4_btn"),
                        ) {
                            Text("Open Meta Muse v4.0 Enterprise Business Suite (343 Tools · Sec 30–49)")
                        }

                        state.lastStatusMessage?.let { status ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = brand.emeraldContainer.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("muse_v6_status_banner"),
                            ) {
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }

            when (state.activeTab) {
                MuseCommandCenterTab.ARCHITECT -> {
                    item(key = "mv6_architect_input") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Architecture Generator",
                                        tint = brand.violet,
                                    )
                                    Column {
                                        Text(
                                            text = "muse.architecture.generator",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Firebase AI Logic • gemini-4-hydrogen -> gemini-3.5-flash-lite failover",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    MuseV6CommandCenterUiState.ARCHITECT_PRESETS.forEachIndexed { idx, (label, presetPrompt) ->
                                        AssistChip(
                                            onClick = { onUpdateObjective(presetPrompt) },
                                            label = { Text(label) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("muse_v6_preset_$idx"),
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = state.architectureObjectiveInput,
                                    onValueChange = onUpdateObjective,
                                    label = { Text("Architecture Objective") },
                                    minLines = 3,
                                    maxLines = 6,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("muse_v6_objective_input"),
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Button(
                                        onClick = { onRunArchitectureGenerator(null) },
                                        enabled = !state.isGeneratingArchitecture,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("muse_v6_run_architect_btn"),
                                    ) {
                                        if (state.isGeneratingArchitecture) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Synthesizing...")
                                        } else {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Run muse.architecture.generator")
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { onExecuteTool("muse.result.evaluator") },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("muse_v6_quick_eval_btn"),
                                    ) {
                                        Text("Self-Eval QC")
                                    }
                                }

                                if (state.isGeneratingArchitecture && state.streamingDraftPreview.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("muse_v6_streaming_preview"),
                                    ) {
                                        Text(
                                            text = state.streamingDraftPreview,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                            modifier = Modifier.padding(10.dp),
                                        )
                                    }
                                }

                                state.generationError?.let { err ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("muse_v6_error_banner"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = err,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(
                                                onClick = onDismissError,
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Dismiss error",
                                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    state.activeBlueprint?.let { blueprint ->
                        item(key = "mv6_active_blueprint") {
                            BlueprintResultCard(
                                blueprint = blueprint,
                                onCopyJson = { onCopyText("Tool Schema JSON", blueprint.newToolSchemaDraftJson) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = maxContentWidth),
                            )
                        }
                    }

                    item(key = "mv6_layers_canvas_preview") {
                        SixLayersCanvasCard(
                            layers = state.intelligenceLayers,
                            pipelineJobs = state.pipelineJobs,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        )
                    }
                }

                MuseCommandCenterTab.COMMAND_20 -> {
                    item(key = "mv6_cmd20_intro") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Command Center 2.0 — 20 Modular Surfaces",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Direct navigation to every live Anika Android module alongside truthful status labels for planned cloud components.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    items(state.commandCenterSections, key = { it.number }) { item ->
                        CommandCenterSectionCard(
                            item = item,
                            onOpen = {
                                when {
                                    item.linkedRoute != null -> onNavigateRoute(item.linkedRoute)
                                    item.targetTab != null -> onSelectTab(item.targetTab)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        )
                    }
                }

                MuseCommandCenterTab.TOOLS_FACTORY -> {
                    if (state.pendingApprovals.isNotEmpty()) {
                        item(key = "mv6_pending_approvals") {
                            PendingApprovalsCard(
                                gates = state.pendingApprovals,
                                onApprove = onApproveGate,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = maxContentWidth),
                            )
                        }
                    }

                    item(key = "mv6_tool_filters") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Tool Registry v6 (${filteredTools.size}/${state.toolRegistry.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                OutlinedTextField(
                                    value = state.toolSearchQuery,
                                    onValueChange = onUpdateToolSearch,
                                    label = { Text("Search tool ID, name, or category") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("muse_v6_tool_search_input"),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilterChip(
                                        selected = state.toolStatusFilter == null,
                                        onClick = { onFilterToolStatus(null) },
                                        label = { Text("All") },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    )
                                    listOf(
                                        MuseImplementationStatus.IMPLEMENTED,
                                        MuseImplementationStatus.TESTED,
                                        MuseImplementationStatus.PLANNED,
                                        MuseImplementationStatus.UNCONNECTED,
                                    ).forEach { st ->
                                        FilterChip(
                                            selected = state.toolStatusFilter == st,
                                            onClick = { onFilterToolStatus(st) },
                                            label = { Text(st.label) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("muse_v6_filter_${st.code.lowercase()}"),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(filteredTools, key = { it.toolId }) { tool ->
                        MuseToolCard(
                            tool = tool,
                            onExecute = { onExecuteTool(tool.toolId) },
                            onToggleEnabled = { onToggleToolEnabled(tool.toolId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        )
                    }

                    item(key = "mv6_factory_agents") {
                        EngineeringAgentsCard(
                            agents = state.engineeringAgents,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        )
                    }

                    item(key = "mv6_pipeline_creator") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "10-Stage Autonomous Engineering Pipeline",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                OutlinedTextField(
                                    value = newJobTitle,
                                    onValueChange = { newJobTitle = it },
                                    label = { Text("New Pipeline Job Title") },
                                    placeholder = { Text("e.g. Base Royalty Ledger v6.1") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("muse_v6_new_job_input"),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = newJobDomain,
                                        onValueChange = { newJobDomain = it },
                                        label = { Text("Domain") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Button(
                                        onClick = {
                                            onCreatePipelineJob(newJobTitle, newJobDomain)
                                            newJobTitle = ""
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("muse_v6_create_job_btn"),
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Queue")
                                    }
                                }
                            }
                        }
                    }

                    items(state.pipelineJobs, key = { it.jobId }) { job ->
                        PipelineJobCard(
                            job = job,
                            onApproveGate = { onApprovePipelineGate(job.jobId) },
                            onAdvance = { onAdvancePipelineJob(job.jobId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        )
                    }
                }

                MuseCommandCenterTab.LAYERS_FABRIC -> {
                    item(key = "mv6_layers_canvas_full") {
                        SixLayersCanvasCard(
                            layers = state.intelligenceLayers,
                            pipelineJobs = state.pipelineJobs,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        )
                    }

                    items(state.intelligenceLayers, key = { it.id }) { layer ->
                        IntelligenceLayerCard(
                            layer = layer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        )
                    }

                    item(key = "mv6_data_fabric_header") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.Storage, contentDescription = null, tint = brand.amber)
                                    Text(
                                        text = "Universal Data Fabric & Digital Twin Boundary",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    text = "Rule: Never auto-merge conflicting records. Always preserve source provenance and separate Owner-Entered, Calculated, Digital Twin Simulation, and Externally Verified figures.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    items(state.dataFabricConnectors, key = { it.id }) { conn ->
                        DataFabricConnectorCard(
                            connector = conn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        )
                    }

                    item(key = "mv6_event_audit_header") {
                        Text(
                            text = "Event Bus & Correlation Audit (${state.eventLog.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        )
                    }

                    items(state.eventLog.take(25), key = { it.eventId }) { evt ->
                        AuditEventCard(
                            event = evt,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = maxContentWidth),
                        )
                    }
                }
            }
        }
    }
}
}

@Composable
private fun InventoryStatPill(label: String, value: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun StatusBadge(status: MuseImplementationStatus) {
    val brand = LocalAnikaBrandColors.current
    val (bg, fg) = when (status) {
        MuseImplementationStatus.VERIFIED, MuseImplementationStatus.DEPLOYED -> brand.emeraldContainer to brand.emerald
        MuseImplementationStatus.TESTED -> brand.cyanContainer to brand.cyan
        MuseImplementationStatus.IMPLEMENTED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        MuseImplementationStatus.IN_DEVELOPMENT -> brand.violetContainer to brand.violet
        MuseImplementationStatus.PLANNED, MuseImplementationStatus.UNCONNECTED -> brand.amberContainer to brand.amber
    }
    Badge(containerColor = bg) {
        Text(
            text = status.code,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun SixLayersCanvasCard(
    layers: List<MuseIntelligenceLayerSpec>,
    pipelineJobs: List<MuseEngineeringPipelineJob>,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val ringPrimary = brand.cyan
    val ringSecondary = brand.emerald
    val ringAccent = brand.violet
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(modifier = Modifier.size(92.dp)) {
                val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                val pad = 10.dp.toPx()
                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = stroke,
                )
                val implementedRatio = (layers.count { it.status == MuseImplementationStatus.IMPLEMENTED }.toFloat() / layers.size.coerceAtLeast(1))
                drawArc(
                    color = ringPrimary,
                    startAngle = -90f,
                    sweepAngle = 360f * implementedRatio,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = stroke,
                )
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = (size.minDimension / 2f) - 22.dp.toPx()
                layers.forEachIndexed { idx, _ ->
                    val angle = (idx * (360f / layers.size.coerceAtLeast(1)) - 90f) * (PI / 180.0)
                    val px = cx + (r * cos(angle)).toFloat()
                    val py = cy + (r * sin(angle)).toFloat()
                    drawCircle(
                        color = if (idx % 2 == 0) ringSecondary else ringAccent,
                        radius = 4.dp.toPx(),
                        center = Offset(px, py),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "6 Intelligence Layers & 10-Stage Topology",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${layers.size} layers active • ${pipelineJobs.size} pipeline jobs tracked with Stage 8 human approval lock.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BlueprintResultCard(
    blueprint: MuseGeneratedArchitectureBlueprint,
    onCopyJson: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
        modifier = modifier.testTag("muse_v6_blueprint_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = blueprint.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${blueprint.modelUsed} • ${blueprint.correlationId} • ${blueprint.generatedAtUtc}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusBadge(blueprint.readinessStatus)
            }

            Text(
                text = blueprint.executiveSummary,
                style = MaterialTheme.typography.bodyMedium,
            )

            if (blueprint.intelligenceLayersUsed.isNotEmpty()) {
                Text(
                    text = "Layers: ${blueprint.intelligenceLayersUsed.joinToString(" • ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.cyan,
                )
            }
            if (blueprint.assignedAgents.isNotEmpty()) {
                Text(
                    text = "Assigned Agents: ${blueprint.assignedAgents.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (blueprint.registeredToolIds.isNotEmpty()) {
                Text(
                    text = "Tools: ${blueprint.registeredToolIds.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.emerald,
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Tool Schema Draft JSON",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(
                            onClick = onCopyJson,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy schema JSON", modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = blueprint.newToolSchemaDraftJson,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }

            if (blueprint.dataFabricGovernanceRule.isNotBlank()) {
                Text(
                    text = "Data Fabric Provenance: ${blueprint.dataFabricGovernanceRule}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (blueprint.tenStageWorkflowPlan.isNotEmpty()) {
                HorizontalDivider()
                Text("10-Stage Execution Plan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                blueprint.tenStageWorkflowPlan.forEachIndexed { idx, step ->
                    Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (blueprint.approvalGateRequirements.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.amberContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Approval & Security Gates", style = MaterialTheme.typography.labelMedium, color = brand.amber, fontWeight = FontWeight.Bold)
                        blueprint.approvalGateRequirements.forEach { req ->
                            Text("• $req", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (blueprint.truthfulnessAndStatusAudit.isNotBlank()) {
                Text(
                    text = "Section 15 Truthfulness Audit: ${blueprint.truthfulnessAndStatusAudit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.amber,
                )
            }
        }
    }
}

@Composable
private fun CommandCenterSectionCard(
    item: MuseCommandCenterSectionItem,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag("muse_v6_section_${item.number}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(36.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.number.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    item.statuses.forEach { StatusBadge(it) }
                }
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Governance: ${item.ownerControlNote}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            OutlinedButton(
                onClick = onOpen,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("muse_v6_open_section_${item.number}"),
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open ${item.title}", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (item.linkedRoute != null) "Open" else "View")
            }
        }
    }
}

@Composable
private fun PendingApprovalsCard(
    gates: List<MusePendingApprovalGate>,
    onApprove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = brand.amberContainer.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, brand.amber),
        modifier = modifier.testTag("muse_v6_pending_approvals_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Lock, contentDescription = "Approval Gates", tint = brand.amber)
                Text("Operator Approval Gates (${gates.count { !it.isApproved }} pending)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            gates.forEach { gate ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(gate.actionTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("${gate.toolId} • ${gate.permissionTier.code}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        Text(gate.rationale, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (gate.isApproved) {
                        Badge(containerColor = brand.emeraldContainer) {
                            Text("APPROVED", color = brand.emerald, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    } else {
                        Button(
                            onClick = { onApprove(gate.approvalId) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("muse_v6_approve_gate_${gate.approvalId}"),
                        ) {
                            Text("Approve")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MuseToolCard(
    tool: MuseToolDescriptor,
    onExecute: () -> Unit,
    onToggleEnabled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (tool.approvalRequired) brand.amber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.testTag("muse_v6_tool_card_${tool.toolId}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tool.toolId,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = brand.cyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${tool.name} (v${tool.version})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Switch(
                    checked = tool.isEnabled,
                    onCheckedChange = { onToggleEnabled() },
                    modifier = Modifier.testTag("muse_v6_toggle_tool_${tool.toolId}"),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                tool.statuses.forEach { StatusBadge(it) }
                Badge(
                    containerColor = if (tool.permissionTier.requiresExplicitApproval) brand.amberContainer else brand.cyanContainer,
                ) {
                    Text(
                        text = tool.permissionTier.code,
                        color = if (tool.permissionTier.requiresExplicitApproval) brand.amber else brand.cyan,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }

            Text(tool.description, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Input: ${tool.inputSchemaJson}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Evidence: ${tool.evidenceNote}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            tool.lastRunSummary?.let { lastRun ->
                Text(
                    text = "Last Run (${tool.lastLifecycle?.label ?: "OK"}): $lastRun",
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.emerald,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Agents: ${tool.authorizedAgents.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onExecute,
                    enabled = tool.isEnabled,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("muse_v6_exec_tool_${tool.toolId}"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (tool.isLocalExecutable) "Execute" else "Check Status")
                }
            }
        }
    }
}

@Composable
private fun EngineeringAgentsCard(
    agents: List<MuseEngineeringAgentSpec>,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "11 Specialized Engineering Factory Agents",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            agents.forEach { agent ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(agent.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${agent.specialty} • Tools: ${agent.assignedToolIds.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    StatusBadge(agent.status)
                }
            }
        }
    }
}

@Composable
private fun PipelineJobCard(
    job: MuseEngineeringPipelineJob,
    onApproveGate: () -> Unit,
    onAdvance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val progress = job.currentStage.stageNumber.toFloat() / MuseWorkflowStage.entries.size.toFloat()
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag("muse_v6_job_card_${job.jobId}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(job.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "${job.targetDomain} • Stage ${job.currentStage.stageNumber}/10: ${job.currentStage.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = brand.cyan,
                    )
                }
                StatusBadge(job.status)
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp),
            )
            Text(job.stageEvidence, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!job.isOperatorApproved) {
                    OutlinedButton(
                        onClick = onApproveGate,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("muse_v6_approve_job_${job.jobId}"),
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Approve Stage 8")
                    }
                } else {
                    Badge(containerColor = brand.emeraldContainer) {
                        Text(
                            text = "GATE APPROVED (${job.approvedBy ?: "Leonard Garcia"})",
                            color = brand.emerald,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = onAdvance,
                    enabled = job.currentStage != MuseWorkflowStage.VERIFICATION,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("muse_v6_advance_job_${job.jobId}"),
                ) {
                    Text(if (job.currentStage == MuseWorkflowStage.VERIFICATION) "Verified" else "Advance Stage")
                }
            }
        }
    }
}

@Composable
private fun IntelligenceLayerCard(
    layer: MuseIntelligenceLayerSpec,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${layer.sectionNumber} ${layer.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                StatusBadge(layer.status)
            }
            Text(layer.summary, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Bindings: ${layer.modelBindings}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Capabilities: ${layer.capabilities.joinToString(" • ")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DataFabricConnectorCard(
    connector: MuseDataFabricConnector,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(connector.sourceName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    connector.statuses.forEach { StatusBadge(it) }
                }
            }
            Text(connector.roleDescription, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Authority: ${connector.authorityClass.label} • Policy: ${connector.conflictPolicy}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = brand.cyan,
            )
            Text(
                text = "Check: ${connector.lastCheckedUtc} — ${connector.evidenceDetail}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AuditEventCard(
    event: MuseAuditEvent,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${event.eventType.code} • ${event.toolId}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = brand.cyan,
                )
                Badge(
                    containerColor = if (event.persistedToRoom) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = if (event.persistedToRoom) "ROOM SAVED" else event.lifecycle.label,
                        color = if (event.persistedToRoom) brand.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
            Text(event.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text(event.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "corr=${event.correlationId} • actor=${event.actor} • ${event.timestampUtc}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
