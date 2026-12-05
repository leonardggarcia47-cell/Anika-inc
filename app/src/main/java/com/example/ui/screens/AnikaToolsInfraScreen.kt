package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bridge.AgentBlueprintUiState
import com.example.bridge.AgentExecutableSkill
import com.example.bridge.AgentToolBinding
import com.example.bridge.AiAgentBlueprint
import com.example.bridge.AnikaInfraTemplateExporter
import com.example.bridge.AnikaToolsInfraUiState
import com.example.bridge.EngineeringExportTarget
import com.example.bridge.HardwareBuildPhase
import com.example.bridge.HardwareNodeSpec
import com.example.bridge.HardwarePartStatus
import com.example.bridge.InfraLabSection
import com.example.bridge.PipelineStage
import com.example.bridge.SoftwareBuildJob
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.BaseWalletAuditSnapshot
import java.util.Locale

@Composable
fun AnikaToolsInfraScreen(
    state: AnikaToolsInfraUiState,
    onSelectSection: (InfraLabSection) -> Unit = {},
    onUpdateAgentObjective: (String) -> Unit = {},
    onGenerateAgentBlueprint: (String) -> Unit = {},
    onInjectBlueprintToHub: (AiAgentBlueprint) -> Unit = {},
    onToggleAgentTool: (String) -> Unit = {},
    onRunAgentSkill: (String) -> Unit = {},
    onCreateBuildJob: (String, String) -> Unit = { _, _ -> },
    onApproveJobGate: (String) -> Unit = {},
    onAdvanceBuildJob: (String) -> Unit = {},
    onSelectExportTarget: (EngineeringExportTarget) -> Unit = {},
    onSelectHardwareNode: (String) -> Unit = {},
    onCycleHardwarePartStatus: (String, String) -> Unit = { _, _ -> },
    onAddHardwareBomPart: (String, String, String, Double, Double) -> Unit = { _, _, _, _, _ -> },
    onAddCustomHardwareNode: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onAdvanceHardwarePhase: (String) -> Unit = {},
    onStageHardwareToMarketplace: (HardwareNodeSpec) -> Unit = {},
    onRefreshHostTelemetry: () -> Unit = {},
    onUpdateBaseAuditAddress: (String) -> Unit = {},
    onRunBaseWalletAudit: (String) -> Unit = {},
    onCopyText: (String, String) -> Unit = { _, _ -> },
    onOpenAnikaHub: () -> Unit = {},
    onOpenMarketplace: () -> Unit = {},
    onOpenToolGrid: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var newJobTitle by remember { mutableStateOf("") }
    var newJobStack by remember { mutableStateOf("Android Kotlin / Compose M3") }
    var newHwTitle by remember { mutableStateOf("") }
    var newHwMcu by remember { mutableStateOf("") }
    var newBomName by remember { mutableStateOf("") }
    var newBomSubsystem by remember { mutableStateOf("Compute / Power") }
    var newBomCost by remember { mutableStateOf("") }
    var newBomWatts by remember { mutableStateOf("") }

    val selectedHw = state.selectedHardwareNode
    val activeJob = state.buildJobs.firstOrNull()

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .testTag("anika_tools_infra_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "infra_header") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("anika_infra_header_card"),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeveloperBoard,
                                    contentDescription = "Anika Engineering & Hardware Forge",
                                    tint = brand.cyan,
                                    modifier = Modifier.size(28.dp),
                                )
                                Column {
                                    Text(
                                        text = "ANIKA INC • ENGINEERING & HARDWARE FORGE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.cyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "AI Agents, Software CI/CD & Hardware Infra",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Badge(containerColor = brand.emeraldContainer) {
                                Text(
                                    text = "FORGE v86",
                                    color = brand.emerald,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            InfraKpiPill(
                                label = "AGENTS",
                                value = "${state.agentTools.count { it.isEnabled }}/${state.agentTools.size}",
                                accent = brand.cyan,
                                modifier = Modifier.weight(1f),
                            )
                            InfraKpiPill(
                                label = "BUILD JOBS",
                                value = "${state.buildJobs.size}",
                                accent = brand.violet,
                                modifier = Modifier.weight(1f),
                            )
                            InfraKpiPill(
                                label = "HW NODES",
                                value = "${state.hardwareNodes.size}",
                                accent = brand.emerald,
                                modifier = Modifier.weight(1f),
                            )
                            InfraKpiPill(
                                label = "HOST CORES",
                                value = "${state.hostTelemetry.cpuCores}x",
                                accent = brand.amber,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        state.statusBanner?.let { banner ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = brand.emeraldContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("infra_status_banner"),
                            ) {
                                Text(
                                    text = banner,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            InfraLabSection.entries.forEach { sec ->
                                FilterChip(
                                    selected = state.activeSection == sec,
                                    onClick = { onSelectSection(sec) },
                                    label = { Text(sec.label) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("infra_tab_${sec.name}"),
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenAnikaHub,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("infra_open_hub_btn"),
                            ) {
                                Text("Hub")
                            }
                            OutlinedButton(
                                onClick = onOpenMarketplace,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("infra_open_marketplace_btn"),
                            ) {
                                Text("Marketplace")
                            }
                            OutlinedButton(
                                onClick = onOpenToolGrid,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("infra_open_tool_grid_btn"),
                            ) {
                                Text("Tool Grid")
                            }
                        }
                    }
                }
            }

            when (state.activeSection) {
                InfraLabSection.AI_AGENTS -> {
                    item(key = "ai_agent_architect") {
                        AiAgentArchitectCard(
                            objective = state.agentObjectiveInput,
                            blueprintState = state.agentBlueprintState,
                            onObjectiveChange = onUpdateAgentObjective,
                            onGenerateBlueprint = onGenerateAgentBlueprint,
                            onInjectBlueprintToHub = onInjectBlueprintToHub,
                            onCopyText = onCopyText,
                        )
                    }

                    item(key = "base_wallet_telemetry_audit") {
                        BaseWalletTelemetryAuditCard(
                            addressInput = state.baseAuditAddressInput,
                            isAuditing = state.isAuditingBaseWallet,
                            snapshot = state.baseWalletAuditSnapshot,
                            errorMessage = state.baseWalletAuditError,
                            onAddressChange = onUpdateBaseAuditAddress,
                            onRunAudit = { onRunBaseWalletAudit(state.baseAuditAddressInput) },
                            onCopyReport = onCopyText,
                        )
                    }

                    item(key = "ai_tools_header") {
                        Text(
                            text = "Registered AI Agent Tools (${state.agentTools.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    items(state.agentTools, key = { it.id }) { tool ->
                        AgentToolBindingCard(
                            tool = tool,
                            onToggle = { onToggleAgentTool(tool.id) },
                        )
                    }

                    item(key = "ai_skills_header") {
                        Text(
                            text = "Executable Agent Skills (${state.agentSkills.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    items(state.agentSkills, key = { it.id }) { skill ->
                        AgentSkillCard(
                            skill = skill,
                            onRunSkill = { onRunAgentSkill(skill.id) },
                        )
                    }
                }

                InfraLabSection.SOFTWARE_ENG -> {
                    item(key = "new_build_job_card") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "7-Stage Software Build Orchestrator",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Creates local build jobs progressing through Spec -> Source -> Policy Audit -> Tests -> Named Approval Gate -> Packaging -> Release.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = newJobTitle,
                                    onValueChange = { newJobTitle = it },
                                    label = { Text("Build Job Title (e.g. Base Bridge Release v2.1)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("new_job_title_input"),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf(
                                        "Android Kotlin / Compose M3",
                                        "Cloud Run / Vertex AI / Firestore",
                                        "Embedded C++ / ARM Cortex-M7",
                                        "Base 8453 Solidity / GSMC2",
                                    ).forEach { stack ->
                                        FilterChip(
                                            selected = newJobStack == stack,
                                            onClick = { newJobStack = stack },
                                            label = { Text(stack) },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (newJobTitle.isNotBlank()) {
                                            onCreateBuildJob(newJobTitle, newJobStack)
                                            newJobTitle = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("create_build_job_btn"),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Queue 7-Stage Build Job")
                                }
                            }
                        }
                    }

                    items(state.buildJobs, key = { it.id }) { job ->
                        SoftwareBuildJobCard(
                            job = job,
                            onApproveGate = { onApproveJobGate(job.id) },
                            onAdvanceStage = { onAdvanceBuildJob(job.id) },
                        )
                    }

                    item(key = "infra_template_exporter") {
                        val exportedCode = remember(state.selectedExportTarget, selectedHw, activeJob) {
                            AnikaInfraTemplateExporter.generateTemplate(
                                target = state.selectedExportTarget,
                                selectedHardware = selectedHw,
                                activeJob = activeJob,
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("infra_template_exporter_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Terminal, contentDescription = null, tint = brand.emerald)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Engineering & Firmware Blueprint Exporter",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    EngineeringExportTarget.entries.forEach { target ->
                                        FilterChip(
                                            selected = state.selectedExportTarget == target,
                                            onClick = { onSelectExportTarget(target) },
                                            label = { Text(target.label) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("export_target_${target.name}"),
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, brand.cardBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = exportedCode,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier
                                            .horizontalScroll(rememberScrollState())
                                            .padding(12.dp),
                                    )
                                }
                                Button(
                                    onClick = { onCopyText(state.selectedExportTarget.label, exportedCode) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("copy_infra_template_btn"),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy ${state.selectedExportTarget.label}")
                                }
                            }
                        }
                    }
                }

                InfraLabSection.HARDWARE_BUILD -> {
                    item(key = "host_hw_telemetry") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("host_hw_telemetry_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Filled.Memory, contentDescription = null, tint = brand.cyan)
                                        Text(
                                            text = "Live Android Host Hardware Probe",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    IconButton(
                                        onClick = onRefreshHostTelemetry,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("refresh_hw_telemetry_btn"),
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh host hardware probe")
                                    }
                                }
                                Text(
                                    text = "${state.hostTelemetry.manufacturer} ${state.hostTelemetry.model} • Board ${state.hostTelemetry.board} • Android SDK ${state.hostTelemetry.androidSdkInt}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "ABIs: ${state.hostTelemetry.hardwareAbi} • Cores: ${state.hostTelemetry.cpuCores} • Max JVM Heap: ${state.hostTelemetry.maxJvmHeapMb} MB",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    item(key = "hw_node_selector") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Anika Hardware Build Nodes (${state.hardwareNodes.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.hardwareNodes.forEach { node ->
                                    FilterChip(
                                        selected = node.id == selectedHw?.id,
                                        onClick = { onSelectHardwareNode(node.id) },
                                        label = { Text(node.codeName) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("hw_node_chip_${node.id}"),
                                    )
                                }
                            }
                        }
                    }

                    selectedHw?.let { hw ->
                        item(key = "hw_workbench_${hw.id}") {
                            HardwareNodeWorkbenchCard(
                                node = hw,
                                onAdvancePhase = { onAdvanceHardwarePhase(hw.id) },
                                onCycleBomStatus = { partId -> onCycleHardwarePartStatus(hw.id, partId) },
                                onStageToMarketplace = { onStageHardwareToMarketplace(hw) },
                                newBomName = newBomName,
                                onNewBomNameChange = { newBomName = it },
                                newBomSubsystem = newBomSubsystem,
                                onNewBomSubsystemChange = { newBomSubsystem = it },
                                newBomCost = newBomCost,
                                onNewBomCostChange = { newBomCost = it },
                                newBomWatts = newBomWatts,
                                onNewBomWattsChange = { newBomWatts = it },
                                onAddBomPart = {
                                    val cost = newBomCost.toDoubleOrNull() ?: 0.0
                                    val watts = newBomWatts.toDoubleOrNull() ?: 0.0
                                    if (newBomName.isNotBlank() && cost > 0.0) {
                                        onAddHardwareBomPart(hw.id, newBomName, newBomSubsystem, cost, watts)
                                        newBomName = ""
                                        newBomCost = ""
                                        newBomWatts = ""
                                    }
                                },
                            )
                        }
                    }

                    item(key = "add_custom_hw_node") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, brand.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Register New Hardware Build Node",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                OutlinedTextField(
                                    value = newHwTitle,
                                    onValueChange = { newHwTitle = it },
                                    label = { Text("Node Title (e.g. Studio DMX Strobe Hub)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("new_hw_title_input"),
                                )
                                OutlinedTextField(
                                    value = newHwMcu,
                                    onValueChange = { newHwMcu = it },
                                    label = { Text("MCU / Compute Target (e.g. RP2040 / CM4)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("new_hw_mcu_input"),
                                )
                                Button(
                                    onClick = {
                                        if (newHwTitle.isNotBlank()) {
                                            onAddCustomHardwareNode(
                                                newHwTitle,
                                                newHwMcu.ifBlank { "ARM Cortex-M7 / USB-C PD" },
                                                "Anika Custom Hardware",
                                                "I2C • SPI • USB-C PD",
                                            )
                                            newHwTitle = ""
                                            newHwMcu = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_hw_node_btn"),
                                ) {
                                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Create Hardware Node")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfraKpiPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AiAgentArchitectCard(
    objective: String,
    blueprintState: AgentBlueprintUiState,
    onObjectiveChange: (String) -> Unit,
    onGenerateBlueprint: (String) -> Unit,
    onInjectBlueprintToHub: (AiAgentBlueprint) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isBusy = blueprintState is AgentBlueprintUiState.Streaming

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_agent_architect_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SmartToy, contentDescription = null, tint = brand.cyan)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FIREBASE AI LOGIC • AGENT ARCHITECT",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "gemini-4-hydrogen -> gemini-3.5-flash-lite Failover",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnikaToolsInfraUiState.AGENT_PRESETS.forEach { (label, prompt) ->
                    AssistChip(
                        onClick = { onObjectiveChange(prompt) },
                        label = { Text(label) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }

            OutlinedTextField(
                value = objective,
                onValueChange = onObjectiveChange,
                label = { Text("Agent, Software & Hardware Engineering Objective") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("agent_objective_input"),
            )

            Button(
                onClick = { onGenerateBlueprint(objective) },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("run_agent_architect_btn"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Streaming Architecture via Firebase.ai…")
                } else {
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate Agent & Hardware Blueprint")
                }
            }

            when (blueprintState) {
                AgentBlueprintUiState.Idle -> Unit
                is AgentBlueprintUiState.Streaming -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agent_streaming_card"),
                    ) {
                        Text(
                            text = blueprintState.rawPartialJson.ifBlank { "Waiting for first token…" },
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                is AgentBlueprintUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agent_blueprint_error_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "AI Error",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = blueprintState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
                is AgentBlueprintUiState.Success -> {
                    val bp = blueprintState.blueprint
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agent_blueprint_result_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bp.blueprintTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Model: ${bp.modelUsed} • ${bp.generatedAtUtc}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.emerald,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onCopyText(
                                            bp.blueprintTitle,
                                            buildString {
                                                appendLine(bp.blueprintTitle)
                                                appendLine(bp.agentTopology)
                                                appendLine("Tools: ${bp.selectedToolBindings.joinToString(", ")}")
                                                appendLine("Software: ${bp.softwareArtifacts.joinToString(", ")}")
                                                appendLine("Hardware: ${bp.hardwareBomTargets.joinToString(", ")}")
                                            },
                                        )
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy blueprint")
                                }
                            }
                            Text(text = bp.agentTopology, style = MaterialTheme.typography.bodySmall)
                            if (bp.selectedToolBindings.isNotEmpty()) {
                                Text(
                                    text = "Tools: ${bp.selectedToolBindings.joinToString(" • ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.cyan,
                                )
                            }
                            if (bp.softwareArtifacts.isNotEmpty()) {
                                Text(
                                    text = "Software: ${bp.softwareArtifacts.joinToString(" • ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            if (bp.hardwareBomTargets.isNotEmpty()) {
                                Text(
                                    text = "Hardware: ${bp.hardwareBomTargets.joinToString(" • ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.violet,
                                )
                            }
                            if (bp.approvalGateRequirements.isNotEmpty()) {
                                Text(
                                    text = "Gates: ${bp.approvalGateRequirements.joinToString(" • ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.amber,
                                )
                            }
                            Button(
                                onClick = { onInjectBlueprintToHub(bp) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("inject_blueprint_hub_btn"),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Inject Blueprint to Anika Hub")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentToolBindingCard(
    tool: AgentToolBinding,
    onToggle: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val tierColor = when (tool.permissionTier) {
        "APPROVAL_GATED" -> brand.amber
        "SAFE_BUILD" -> brand.cyan
        else -> brand.emerald
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (tool.isEnabled) tierColor.copy(alpha = 0.45f) else brand.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agent_tool_card_${tool.id}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = tool.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Badge(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(
                            text = tool.permissionTier,
                            color = tierColor,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
                Text(
                    text = tool.role,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${tool.endpointOrModule} • ${tool.lastRunSummary}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.cyan,
                )
            }
            Switch(
                checked = tool.isEnabled,
                onCheckedChange = { onToggle() },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("tool_toggle_${tool.id}"),
            )
        }
    }
}

@Composable
private fun AgentSkillCard(
    skill: AgentExecutableSkill,
    onRunSkill: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agent_skill_card_${skill.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = skill.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = skill.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onRunSkill,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("run_skill_${skill.id}"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Run")
                }
            }
            Text(
                text = "Tools: ${skill.requiredTools.joinToString(" + ")}",
                style = MaterialTheme.typography.labelSmall,
                color = brand.violet,
            )
            skill.lastExecutionOutput?.let { out ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("skill_output_${skill.id}"),
                ) {
                    Text(
                        text = out,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SoftwareBuildJobCard(
    job: SoftwareBuildJob,
    onApproveGate: () -> Unit,
    onAdvanceStage: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isAtRelease = job.currentStage == PipelineStage.GATEWAY_PROMOTION
    val needsApprovalToAdvance = job.currentStage == PipelineStage.APPROVAL_GATE && !job.isOperatorApproved

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (isAtRelease) brand.emerald else if (needsApprovalToAdvance) brand.amber else brand.cardBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("build_job_card_${job.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${job.targetStack} • ${job.id}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = brand.cyan,
                    )
                }
                Badge(
                    containerColor = if (isAtRelease) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = job.currentStage.label,
                        color = if (isAtRelease) brand.emerald else brand.violet,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { job.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isAtRelease) brand.emerald else brand.cyan,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (job.isOperatorApproved) Icons.Filled.VerifiedUser else Icons.Filled.Lock,
                    contentDescription = null,
                    tint = if (job.isOperatorApproved) brand.emerald else brand.amber,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (job.isOperatorApproved) {
                        "Approval Gate Signed: ${job.approvedBy ?: "Leonard Garcia"}"
                    } else {
                        "Approval Gate Locked (Required before Stage 6+ Packaging)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (job.isOperatorApproved) brand.emerald else brand.amber,
                )
            }

            job.eventHistory.takeLast(2).forEach { evt ->
                Text(
                    text = "• $evt",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onApproveGate,
                    enabled = !job.isOperatorApproved,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("approve_job_${job.id}"),
                ) {
                    Text(if (job.isOperatorApproved) "Approved" else "Approve Gate")
                }
                Button(
                    onClick = onAdvanceStage,
                    enabled = !isAtRelease,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("advance_job_${job.id}"),
                ) {
                    Text(if (isAtRelease) "Completed 7/7" else "Advance Stage")
                }
            }
        }
    }
}

@Composable
private fun HardwareNodeWorkbenchCard(
    node: HardwareNodeSpec,
    onAdvancePhase: () -> Unit,
    onCycleBomStatus: (String) -> Unit,
    onStageToMarketplace: () -> Unit,
    newBomName: String,
    onNewBomNameChange: (String) -> Unit,
    newBomSubsystem: String,
    onNewBomSubsystemChange: (String) -> Unit,
    newBomCost: String,
    onNewBomCostChange: (String) -> Unit,
    newBomWatts: String,
    onNewBomWattsChange: (String) -> Unit,
    onAddBomPart: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hw_workbench_${node.id}"),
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
                        text = "${node.codeName} • ${node.targetDomain}",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = node.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Badge(containerColor = brand.emeraldContainer) {
                    Text(
                        text = node.phase.label,
                        color = brand.emerald,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Text(
                text = "Compute: ${node.mcuOrCompute}\nBus: ${node.busInterfaces}\nFirmware: ${node.firmwareTarget}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InfraKpiPill(
                    label = "EST. BOM",
                    value = String.format(Locale.US, "$%.2f", node.totalBomCostUsd),
                    accent = brand.emerald,
                    modifier = Modifier.weight(1f),
                )
                InfraKpiPill(
                    label = "PEAK POWER",
                    value = String.format(Locale.US, "%.1f W", node.peakPowerWatts),
                    accent = brand.amber,
                    modifier = Modifier.weight(1f),
                )
                InfraKpiPill(
                    label = "READINESS",
                    value = "${node.readinessPercent}%",
                    accent = brand.cyan,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "Bench: ${node.lastBenchmarkNote}",
                style = MaterialTheme.typography.bodySmall,
                color = brand.emerald,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onAdvancePhase,
                    enabled = node.phase != HardwareBuildPhase.PRODUCTION,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("advance_hw_phase_btn"),
                ) {
                    Text(if (node.phase == HardwareBuildPhase.PRODUCTION) "Production" else "Advance Phase")
                }
                Button(
                    onClick = onStageToMarketplace,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("stage_hw_marketplace_btn"),
                ) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Stage to Market", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            HorizontalDivider(color = brand.cardBorder)

            Text(
                text = "Bill of Materials (${node.verifiedPartCount}/${node.bomParts.size} Ready) — Tap status to advance",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )

            node.bomParts.forEach { part ->
                val partColor = when (part.status) {
                    HardwarePartStatus.BENCH_VERIFIED, HardwarePartStatus.IN_STOCK -> brand.emerald
                    HardwarePartStatus.ORDERED -> brand.cyan
                    HardwarePartStatus.NEEDED -> brand.amber
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, partColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onCycleBomStatus(part.id) }
                        .minimumInteractiveComponentSize()
                        .testTag("cycle_bom_${part.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = part.name,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${part.subsystem} • $${String.format(Locale.US, "%.2f", part.unitCostUsd)} • ${String.format(Locale.US, "%.1f", part.powerDrawWatts)}W",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Badge(containerColor = MaterialTheme.colorScheme.surface) {
                            Text(
                                text = part.status.label,
                                color = partColor,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = brand.cardBorder)
            Text(
                text = "Add BOM Component",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
                value = newBomName,
                onValueChange = onNewBomNameChange,
                label = { Text("Component Name (e.g. OLED Display 128x64)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_bom_name_input"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newBomCost,
                    onValueChange = onNewBomCostChange,
                    label = { Text("Cost USD") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_bom_cost_input"),
                )
                OutlinedTextField(
                    value = newBomWatts,
                    onValueChange = onNewBomWattsChange,
                    label = { Text("Watts") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_bom_watts_input"),
                )
                Button(
                    onClick = onAddBomPart,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .minimumInteractiveComponentSize()
                        .testTag("add_bom_part_btn"),
                ) {
                    Text("Add")
                }
            }
        }
    }
}

@Composable
private fun BaseWalletTelemetryAuditCard(
    addressInput: String,
    isAuditing: Boolean,
    snapshot: BaseWalletAuditSnapshot?,
    errorMessage: String?,
    onAddressChange: (String) -> Unit,
    onRunAudit: () -> Unit,
    onCopyReport: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("base_wallet_telemetry_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = brand.emerald)
                    Column {
                        Text(
                            text = "BASE L2 (8453) • CONTRACT & WALLET AUDIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Live Balance, Nonce & 7 Anika Contract Bytecode",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Badge(containerColor = brand.cyanContainer) {
                    Text(
                        text = "READ RPC",
                        color = brand.cyan,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            OutlinedTextField(
                value = addressInput,
                onValueChange = onAddressChange,
                label = { Text("Treasury / Wallet Address (Base Mainnet)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("base_audit_address_input"),
            )

            Button(
                onClick = onRunAudit,
                enabled = !isAuditing,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("run_base_audit_btn"),
            ) {
                if (isAuditing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Auditing Base Mainnet (8453)…")
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Run Base 8453 Audit")
                }
            }

            errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("base_audit_error_card"),
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            snapshot?.let { snap ->
                val liveCount = snap.contractReports.count { it.hasLiveBytecode }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("base_audit_result_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${snap.ensName} • Block #${snap.blockNumber}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.emerald,
                                )
                                Text(
                                    text = "ETH: ${snap.ethBalance.toPlainString()} • Nonce: ${snap.transactionNonce} • Contracts Live: $liveCount/${snap.contractReports.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val summary = buildString {
                                        appendLine("Base 8453 Audit (${snap.auditedAtUtc})")
                                        appendLine("Address: ${snap.walletAddress} (${snap.ensName})")
                                        appendLine("Block: ${snap.blockNumber} | ETH: ${snap.ethBalance.toPlainString()} | Nonce: ${snap.transactionNonce}")
                                        snap.contractReports.forEach { c ->
                                            appendLine("- ${c.contractName} [${c.tag}]: ${if (c.hasLiveBytecode) "LIVE (${c.bytecodeSizeBytes}B)" else "NO CODE"} (${c.address})")
                                        }
                                    }
                                    onCopyReport("Base 8453 Audit", summary)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Base audit")
                            }
                        }
                        HorizontalDivider(color = brand.cardBorder)
                        snap.contractReports.forEach { report ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${report.contractName} (${report.tag})",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = if (report.hasLiveBytecode) "LIVE • ${report.bytecodeSizeBytes}B" else "NO CODE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (report.hasLiveBytecode) brand.emerald else brand.amber,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
