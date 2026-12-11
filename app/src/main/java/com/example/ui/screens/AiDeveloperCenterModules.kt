package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EngineeringCycleStage
import com.example.nexus.AiDevCenterUiState
import com.example.nexus.ContractFactoryCategory
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.LeonardGarciaRegistry
import java.util.Locale

@Composable
internal fun AiDevCard(
    title: String,
    badge: String? = null,
    borderAlpha: Float = 0.35f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = borderAlpha)),
        modifier = modifier.fillMaxWidth(),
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = brand.cyanContainer,
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
internal fun AgentWorkspaceModule(
    state: AiDevCenterUiState,
    onCreateCycleTask: (title: String, objective: String, agent: String) -> Unit,
    onInspectContracts: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    AiDevCard(
        title = "Autonomous AI Engineering Hierarchy (7 Agents)",
        badge = "${state.agentProfiles.size} ACTIVE",
    ) {
        Text(
            text = "Dev Sandbox operations run autonomously. Production Base Mainnet (8453) contract deployments and asset broadcasts strictly require Leonard Garcia's Coinbase Wallet signature.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    onCreateCycleTask(
                        "Base IP & Contract Readiness Cycle",
                        "Inspect Base contracts, audit sandbox modules, run 11-gate lab, and stage unlocked IP assets.",
                        "ANIKA COMMAND",
                    )
                },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("workspace_start_cycle_btn"),
            ) {
                Text("Start 12-Step Cycle")
            }
            OutlinedButton(
                onClick = onInspectContracts,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("workspace_inspect_base_btn"),
            ) {
                Text("Inspect Base 8453")
            }
        }
    }

    state.agentProfiles.forEach { agent ->
        AiDevCard(
            title = agent.agentName,
            badge = "${agent.currentStage} • ${agent.tasksCompleted} ops",
            borderAlpha = 0.28f,
        ) {
            Text(
                text = agent.roleTitle,
                style = MaterialTheme.typography.labelMedium,
                color = brand.emerald,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = agent.specialty,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Sandbox: ${agent.devSandboxAccess} | Mainnet: ${agent.prodWalletAccess}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = brand.cyan,
            )
            Text(
                text = "Assigned Tools: ${agent.assignedToolsCsv}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Latest: ${agent.lastActionSummary}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SourceExplorerModule(
    state: AiDevCenterUiState,
    onSelectFile: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val selected = state.selectedWorkspaceFile
    AiDevCard(
        title = "Workspace & Project Source Index",
        badge = "${state.workspaceFiles.size} FILES",
    ) {
        Text(
            text = "Read-only project index references live ANIKA architecture while sandbox/ files support agent editing & safe rollback.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.workspaceFiles.forEach { file ->
                FilterChip(
                    selected = file.id == selected?.id,
                    onClick = { onSelectFile(file.id) },
                    label = { Text("${file.relativePath.substringAfterLast('/')} (v${file.versionNumber})") },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("source_file_${file.id}"),
                )
            }
        }
    }

    if (selected != null) {
        AiDevCard(
            title = selected.relativePath,
            badge = if (selected.isReadOnlyProjectRef) "READ-ONLY REF" else "SANDBOX v${selected.versionNumber}",
        ) {
            Text(
                text = "Language: ${selected.language} • Author: ${selected.lastModifiedByAgent} • SHA256: ${selected.sha256Digest.take(16)}…",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = selected.content.take(2400),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(10.dp),
                )
            }
            OutlinedButton(
                onClick = { onCopyText(selected.relativePath, selected.content) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("copy_source_file_btn"),
            ) {
                Text("Copy Source Content")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiCodeGeneratorModule(
    state: AiDevCenterUiState,
    onGenerateAiCode: (kind: String, specification: String, agent: String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    var selectedKind by remember { mutableStateOf("Kotlin Module") }
    var specInput by remember {
        mutableStateOf("Build an unlocked Base 8453 IP attestation validator helper for Anika Catalog records.")
    }
    val kinds = listOf("Kotlin Module", "Room Entity", "API Interface", "Compose Card", "Solidity Helper", "Technical Docs")

    AiDevCard(
        title = "Firebase AI Code Generator (gemini-4-hydrogen -> 3.5-flash-lite)",
        badge = if (state.isBusy) "GENERATING" else "FIREBASE AI",
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            kinds.forEach { k ->
                FilterChip(
                    selected = selectedKind == k,
                    onClick = { selectedKind = k },
                    label = { Text(k) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
            }
        }
        OutlinedTextField(
            value = specInput,
            onValueChange = { specInput = it },
            label = { Text("Engineering Specification") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("ai_code_spec_input"),
        )
        Button(
            onClick = { onGenerateAiCode(selectedKind, specInput, "GEMINI") },
            enabled = state.isOwnerEditMode && !state.isBusy && specInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("ai_dev_generate_code_btn"),
        ) {
            Text(
                when {
                    !state.isOwnerEditMode -> "Owner-Side Mode Required to Generate"
                    state.isBusy -> "Generating via Gemini..."
                    else -> "Generate Sandbox Artifact with Gemini"
                },
            )
        }
    }

    state.lastToolOutput?.let { out ->
        AiDevCard(title = "Latest Generator / Tool Output", badge = "OUTPUT") {
            Text(
                text = out.take(1800),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )
            OutlinedButton(
                onClick = { onCopyText("Generated Output", out) },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Copy Output")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BuildAndRepoToolsModule(
    state: AiDevCenterUiState,
    onExecuteTool: (toolId: String, inputArg: String, agent: String) -> Unit,
) {
    var categoryFilter by remember { mutableStateOf("ALL") }
    var argInput by remember { mutableStateOf("AnikaCatalogModule") }
    val filtered = remember(state.devTools, categoryFilter) {
        when (categoryFilter) {
            "ALL" -> state.devTools
            else -> state.devTools.filter { it.category.equals(categoryFilter, ignoreCase = true) }
        }
    }

    AiDevCard(
        title = "31 AI Developer Tools (13 Code • 10 Build • 8 Repo)",
        badge = "${state.devTools.size} TOOLS",
    ) {
        OutlinedTextField(
            value = argInput,
            onValueChange = { argInput = it },
            label = { Text("Target Symbol, Path, Branch or Compiler Log") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("dev_tool_arg_input"),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("ALL", "CODE", "BUILD", "REPO", "CUSTOM_AGENT_TOOL").forEach { cat ->
                FilterChip(
                    selected = categoryFilter == cat,
                    onClick = { categoryFilter = cat },
                    label = { Text(cat.replace("_AGENT_TOOL", "")) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("tool_filter_$cat"),
                )
            }
        }
        state.lastToolOutput?.let { out ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = out.take(600),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }

    filtered.forEach { tool ->
        AiDevCard(
            title = "${tool.displayName} (${tool.toolId})",
            badge = "${tool.category} • ${tool.executionCount}x",
            borderAlpha = 0.25f,
        ) {
            Text(
                text = tool.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Tier: ${tool.permissionTier} • Avg: ${tool.avgLatencyMs}ms • Review: ${tool.securityReviewStatus}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
            )
            if (tool.lastOutputSummary.isNotBlank()) {
                Text(
                    text = "Last: ${tool.lastOutputSummary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalAnikaBrandColors.current.emerald,
                )
            }
            Button(
                onClick = { onExecuteTool(tool.toolId, argInput, tool.createdByAgent) },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("execute_tool_${tool.toolId}"),
            ) {
                Text("Run ${tool.toolId}")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ContractFactoryModule(
    state: AiDevCenterUiState,
    onInspectContracts: () -> Unit,
    onGenerateContract: (ContractFactoryCategory, String, String, String, Boolean) -> Unit,
    onSelectContract: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(ContractFactoryCategory.IP_REGISTRY) }
    var nameInput by remember { mutableStateOf(ContractFactoryCategory.IP_REGISTRY.defaultContractName) }
    var symbolInput by remember { mutableStateOf(ContractFactoryCategory.IP_REGISTRY.defaultSymbol) }
    var objectiveInput by remember {
        mutableStateOf("Verify Base 8453 individual IP ownership & metadata hashes without auto-locking assets.")
    }
    var useAi by remember { mutableStateOf(false) }

    AiDevCard(
        title = "Smart Contract Factory • Existing Base Inspection",
        badge = "BASE 8453",
    ) {
        Text(
            text = "Inspects existing ANIKA Base contracts (${LeonardGarciaRegistry.allContracts.size} registry + Nexus factory deployments) before scaffolding new Solidity modules.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = onInspectContracts,
            enabled = !state.isBusy,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("inspect_existing_contracts_btn"),
        ) {
            Text("Inspect Existing Base Contracts First")
        }
        state.lastExistingContractsInspection?.let { rep ->
            Text(
                text = "Balance: ${rep.ownerBalanceFormatted} • Nonce: ${rep.ownerNonce}\n${rep.recommendedAction}",
                style = MaterialTheme.typography.labelSmall,
                color = LocalAnikaBrandColors.current.emerald,
            )
            rep.existingContractsSummary.take(6).forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }

    AiDevCard(
        title = "Generate Solidity 0.8.24 Contract Bundle",
        badge = selectedCategory.code,
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ContractFactoryCategory.entries.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = {
                        selectedCategory = cat
                        nameInput = cat.defaultContractName
                        symbolInput = cat.defaultSymbol
                    },
                    label = { Text(cat.code) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("contract_cat_${cat.code}"),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Contract Name") },
                singleLine = true,
                modifier = Modifier.weight(2f).testTag("contract_name_input"),
            )
            OutlinedTextField(
                value = symbolInput,
                onValueChange = { symbolInput = it },
                label = { Text("Symbol") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("contract_symbol_input"),
            )
        }
        OutlinedTextField(
            value = objectiveInput,
            onValueChange = { objectiveInput = it },
            label = { Text("Contract Objective") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Enhance Solidity via Gemini AI", style = MaterialTheme.typography.bodySmall)
            Switch(
                checked = useAi,
                onCheckedChange = { useAi = it },
                modifier = Modifier.testTag("contract_use_ai_switch"),
            )
        }
        Button(
            onClick = { onGenerateContract(selectedCategory, nameInput, symbolInput, objectiveInput, useAi) },
            enabled = !state.isBusy,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("generate_contract_bundle_btn"),
        ) {
            Text("Generate Solidity, Interface, Deploy & Test Suite")
        }
    }

    val selectedSc = state.selectedContract
    if (selectedSc != null) {
        AiDevCard(
            title = "Artifact: ${selectedSc.contractName} (${selectedSc.symbolOrTag})",
            badge = "${selectedSc.testingLabScore}/11 GATES",
        ) {
            if (state.smartContracts.size > 1) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.smartContracts.forEach { sc ->
                        FilterChip(
                            selected = sc.id == selectedSc.id,
                            onClick = { onSelectContract(sc.id) },
                            label = { Text(sc.contractName) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
            }
            Text(
                text = "Predicted CREATE: ${selectedSc.predictedAddress}\nEst Gas: ${selectedSc.estimatedGasUnits} (~${selectedSc.estimatedCostEth} ETH)",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = selectedSc.soliditySource.take(1500),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(10.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onCopyText("${selectedSc.contractName}.sol", selectedSc.soliditySource) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Text("Copy Solidity")
                }
                OutlinedButton(
                    onClick = { onCopyText("${selectedSc.contractName}.abi.json", selectedSc.abiJson) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Text("Copy ABI JSON")
                }
            }
        }
    }
}

@Composable
internal fun ContractTestingLabModule(
    state: AiDevCenterUiState,
    onRunElevenGateLab: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val selectedSc = state.selectedContract
    AiDevCard(
        title = "11-Gate Autonomous Smart Contract Testing Lab",
        badge = selectedSc?.testingLabStatus ?: "NO CONTRACT",
    ) {
        Text(
            text = "Executes syntax, ABI, test-suite, fuzz, static security, CEI reentrancy, access control, EIP-170 size, Base RPC preflight, and wallet-gate verification. External CLI binaries (`solc`, `forge`, `slither`, `myth`, `echidna`) are checked honestly on runtime.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (selectedSc != null) {
            Button(
                onClick = { onRunElevenGateLab(selectedSc.id) },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("run_11_gate_lab_btn"),
            ) {
                Text("Run 11-Gate Testing Lab on ${selectedSc.contractName}")
            }
            Text(
                text = selectedSc.securityAuditNotes,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = brand.cyan,
            )
        } else {
            Text(
                text = "Generate or select a contract in Smart Contract Factory first.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    state.lastElevenGateResults.forEach { gate ->
        val badgeColor = when (gate.status) {
            "PASS" -> brand.emerald
            "FAIL" -> MaterialTheme.colorScheme.error
            else -> brand.amber
        }
        AiDevCard(
            title = "Gate ${gate.gateNumber}: ${gate.gateTitle}",
            badge = gate.status,
            borderAlpha = 0.25f,
        ) {
            Text(
                text = "Tool checked: ${gate.externalToolChecked}",
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = gate.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun BaseDeployCenterModule(
    state: AiDevCenterUiState,
    onConnectWallet: () -> Unit,
    onDeployWithWallet: (String) -> Unit,
    onVerifyReceipt: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    AiDevCard(
        title = "Base Mainnet (8453) Deployment Center",
        badge = if (state.connectedWalletAddress.isNullOrBlank()) "WALLET REQUIRED" else "WALLET READY",
    ) {
        Text(
            text = "Owner Treasury: ${state.connectedWalletAddress ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS} • Coinbase Wallet Installed: ${state.isCoinbaseWalletInstalled}",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
        )
        if (state.connectedWalletAddress.isNullOrBlank()) {
            Button(
                onClick = onConnectWallet,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("deploy_connect_wallet_btn"),
            ) {
                Text("Connect Coinbase Wallet for Base 8453 Signing")
            }
        }
    }

    if (state.smartContracts.isEmpty()) {
        AiDevCard(title = "No Staged Factory Contracts Yet", badge = "EMPTY") {
            Text(
                text = "Create and pass 11-Gate testing in Contract Factory / Testing Lab to stage a Base deployment.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }

    state.smartContracts.forEach { sc ->
        AiDevCard(
            title = "${sc.contractName} (${sc.contractType})",
            badge = sc.deploymentStatus,
        ) {
            Text(
                text = "Lab Score: ${sc.testingLabScore}/11 • Est Gas: ${sc.estimatedGasUnits} (~${sc.estimatedCostEth} ETH)",
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                text = "Predicted: ${sc.predictedAddress}\nDeployed: ${sc.deployedAddress.ifBlank { "Pending signature/receipt" }}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onDeployWithWallet(sc.id) },
                    enabled = sc.testingLabScore >= 9 && !state.isBusy,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("deploy_contract_wallet_btn"),
                ) {
                    Text("Sign Deploy")
                }
                OutlinedButton(
                    onClick = { onVerifyReceipt(sc.id) },
                    enabled = sc.deployTxHash.isNotBlank() && !state.isBusy,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("verify_contract_receipt_btn"),
                ) {
                    Text("Verify Tx")
                }
            }
            if (sc.deployTxHash.isNotBlank()) {
                OutlinedButton(
                    onClick = { onCopyText("Deploy Tx Hash", sc.deployTxHash) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("Copy Tx ${sc.deployTxHash.take(12)}…")
                }
            }
        }
    }
}

@Composable
internal fun AssetBroadcastEngineModule(
    state: AiDevCenterUiState,
    onDiscoverAssets: () -> Unit,
    onToggleCandidate: (String) -> Unit,
    onStageBatch: (String) -> Unit,
    onSignBroadcastWithWallet: (String) -> Unit,
    onVerifyBroadcastReceipt: (String) -> Unit,
) {
    var batchTitleInput by remember { mutableStateOf("Anika Master IP Base Provenance Batch") }
    val brand = LocalAnikaBrandColors.current

    AiDevCard(
        title = "Autonomous Base IP Asset Broadcasting Engine",
        badge = "${state.discoveredIpCandidates.size} DISCOVERED",
    ) {
        Text(
            text = "Discovers individual songs, videos, apps, tools, and IP deeds individually while strictly preserving UNLOCKED_AVAILABLE state. Broadcast transactions require owner Coinbase Wallet signature.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = onDiscoverAssets,
            enabled = !state.isBusy,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("discover_ip_assets_btn"),
        ) {
            Text("Discover Individual Unlocked IP Assets")
        }
        if (state.discoveredIpCandidates.isNotEmpty()) {
            OutlinedTextField(
                value = batchTitleInput,
                onValueChange = { batchTitleInput = it },
                label = { Text("Broadcast Batch Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("broadcast_batch_title_input"),
            )
            state.discoveredIpCandidates.take(15).forEach { cand ->
                val checked = cand.sourceAssetId in state.selectedCandidateIds
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleCandidate(cand.sourceAssetId) },
                        modifier = Modifier.testTag("broadcast_cand_${cand.sourceAssetId}"),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cand.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${cand.sourceRegistry} • $${String.format(Locale.US, "%.0f", cand.ownerDeclaredValueUsd)} • ${cand.lockStatusInvariant}",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                        )
                    }
                }
            }
            Button(
                onClick = { onStageBatch(batchTitleInput) },
                enabled = !state.isBusy && state.selectedCandidateIds.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("stage_broadcast_batch_btn"),
            ) {
                Text("Stage Metadata + Simulate Batch (${state.selectedCandidateIds.size} selected)")
            }
        }
    }

    state.broadcastBatches.forEach { batch ->
        AiDevCard(
            title = batch.batchTitle,
            badge = batch.walletApprovalStatus,
        ) {
            Text(
                text = "Target: ${batch.targetContractName} (${batch.targetContractAddress.take(12)}…) • ${batch.assetCount} assets • $${String.format(Locale.US, "%.0f", batch.totalDeclaredValueUsd)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = "IPFS/Digest: ${batch.ipfsPinStatus}\nEst Gas: ${batch.estimatedGasUnits} (~$${String.format(Locale.US, "%.4f", batch.estimatedCostUsd)} USD)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSignBroadcastWithWallet(batch.id) },
                    enabled = !state.isBusy && batch.txHash.isBlank(),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("sign_broadcast_batch_btn"),
                ) {
                    Text("Sign Broadcast")
                }
                OutlinedButton(
                    onClick = { onVerifyBroadcastReceipt(batch.id) },
                    enabled = !state.isBusy && batch.txHash.isNotBlank(),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("verify_broadcast_batch_btn"),
                ) {
                    Text("Verify & Reconcile")
                }
            }
        }
    }
}

@Composable
internal fun ToolFactoryRegistryModule(
    state: AiDevCenterUiState,
    onBuildCustomTool: (objective: String, useAi: Boolean) -> Unit,
) {
    var objectiveInput by remember { mutableStateOf("Validate Base ERC-721 metadata URI JSON checksums") }
    var useAi by remember { mutableStateOf(false) }

    AiDevCard(
        title = "AI-Owned Developer Tool Factory",
        badge = "${state.devTools.count { it.isCustomCreated }} CUSTOM",
    ) {
        Text(
            text = "Checks duplicates across all existing developer/agent tools, generates typed schema & Kotlin source, runs isolated unit check + ANIKA SENTINEL review, and registers live.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = objectiveInput,
            onValueChange = { objectiveInput = it },
            label = { Text("New Developer Tool Objective") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("custom_tool_objective_input"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Design Tool via Gemini AI", style = MaterialTheme.typography.bodySmall)
            Switch(checked = useAi, onCheckedChange = { useAi = it })
        }
        Button(
            onClick = { onBuildCustomTool(objectiveInput, useAi) },
            enabled = state.isOwnerEditMode && !state.isBusy && objectiveInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("build_custom_tool_btn"),
        ) {
            Text(
                if (state.isOwnerEditMode) {
                    "Build, Audit & Register Developer Tool"
                } else {
                    "Owner-Side Mode Required to Build Tool"
                },
            )
        }
    }

    state.devTools.filter { it.isCustomCreated }.forEach { custom ->
        AiDevCard(
            title = "${custom.displayName} (${custom.toolId})",
            badge = custom.securityReviewStatus,
        ) {
            Text(custom.description, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Signature: ${custom.interfaceSignature} • Calls: ${custom.executionCount} • Avg: ${custom.avgLatencyMs}ms",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
internal fun AgentTaskManagerModule(
    state: AiDevCenterUiState,
    onCreateCycleTask: (String, String, String) -> Unit,
    onAdvanceStage: (String, Boolean) -> Unit,
) {
    var titleInput by remember { mutableStateOf("Audit & Broadcast New IP Catalog Batch") }
    var objectiveInput by remember { mutableStateOf("Execute 12-stage cycle with owner wallet gate at Stage 8.") }

    AiDevCard(
        title = "12-Step Autonomous Engineering Cycle",
        badge = "${state.agentTasks.size} TASKS",
    ) {
        Text(
            text = "Stages: ${EngineeringCycleStage.entries.joinToString(" -> ") { it.code }}",
            style = MaterialTheme.typography.labelSmall,
            color = LocalAnikaBrandColors.current.cyan,
        )
        OutlinedTextField(
            value = titleInput,
            onValueChange = { titleInput = it },
            label = { Text("Cycle Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("cycle_task_title_input"),
        )
        OutlinedTextField(
            value = objectiveInput,
            onValueChange = { objectiveInput = it },
            label = { Text("Cycle Objective") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onCreateCycleTask(titleInput, objectiveInput, "ANIKA COMMAND") },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("create_cycle_task_btn"),
        ) {
            Text("Launch 12-Stage Cycle Task")
        }
    }

    state.agentTasks.forEach { task ->
        AiDevCard(
            title = task.title,
            badge = "STAGE ${task.stageIndex}/12 • ${task.currentCycleStage}",
        ) {
            Text(
                text = "Owner: ${task.assignedAgentName} • Status: ${task.status} • Wallet Approved: ${task.ownerApproved}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = task.evidenceLog.lines().takeLast(4).joinToString("\n"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (task.status != "COMPLETED") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onAdvanceStage(task.id, false) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("advance_cycle_task_${task.id}"),
                    ) {
                        Text("Advance Next Stage")
                    }
                    if (task.currentCycleStage == "DEPLOY" || task.status == "AWAITING_WALLET_APPROVAL") {
                        OutlinedButton(
                            onClick = { onAdvanceStage(task.id, true) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("approve_cycle_deploy_${task.id}"),
                        ) {
                            Text("Grant Wallet Gate")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BuildDeployHistoryModule(state: AiDevCenterUiState) {
    AiDevCard(
        title = "Repo History, Commits & Rollback Ledger",
        badge = "${state.repoHistory.size} COMMITS",
    ) {
        state.repoHistory.take(12).forEach { c ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${c.actionType} [${c.branchName}] • ${c.title}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${c.commitHash} • ${c.authorAgent} • ${c.remoteRepoStatus} • ${c.createdAtUtc}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }

    AiDevCard(
        title = "Build, Test & Static Analysis Reports",
        badge = "${state.buildReports.size} REPORTS",
    ) {
        if (state.buildReports.isEmpty()) {
            Text(
                text = "Run any of the 10 Build/Test tools in App Build & Repo to record verification reports.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        state.buildReports.take(12).forEach { rpt ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${rpt.reportType} (${rpt.toolId}) -> ${rpt.status}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${rpt.summary} (${rpt.durationMs}ms • ${rpt.triggeredByAgent})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}

@Composable
internal fun SecurityAuditCenterModule(state: AiDevCenterUiState) {
    val brand = LocalAnikaBrandColors.current
    val unlockedCount = state.broadcastItems.count { it.lockStatusInvariant == "UNLOCKED_AVAILABLE" }
    AiDevCard(
        title = "ANIKA SENTINEL & ANIKA AUDITOR — Security Posture",
        badge = "ZERO-TRUST",
    ) {
        Text(
            text = "• Sandbox Autonomy: Enabled inside isolated sandbox/ workspace.\n" +
                "• Base Mainnet (8453) Deploys & IP Broadcasts: Strictly gated on owner Coinbase Wallet signature (${LeonardGarciaRegistry.VALIDATOR_ENS}).\n" +
                "• Play Creator Track Compliance: Zero prohibited ad SDKs or sensitive permissions; zero hardcoded API keys.\n" +
                "• IP-LIQUIDATOR Unlock Invariant: Verified across $unlockedCount broadcast records (`UNLOCKED_AVAILABLE`).\n" +
                "• Custom Tool Audit: ${state.devTools.count { it.isCustomCreated }} agent-built tools audited by ANIKA SENTINEL.",
            style = MaterialTheme.typography.bodySmall,
            color = brand.emerald,
        )
    }
}

@Composable
internal fun LiveBaseMonitorModule(
    state: AiDevCenterUiState,
    onRefreshMonitor: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    AiDevCard(
        title = "Live Base Mainnet (Chain ID 8453) Telemetry Monitor",
        badge = "CDP: ${state.cdpStatusBadge}",
    ) {
        Text(
            text = "Base Block: #${state.baseBlockNumber} • Gas: ${state.baseGasGwei} gwei • ETH/USD: $${String.format(Locale.US, "%.2f", state.ethUsdPrice)}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
        )
        state.lastLiveRpcTelemetry?.let { tel ->
            Text(
                text = "RPC Endpoint: ${tel.rpcEndpoint}\nOwner Balance: ${tel.ethBalanceFormatted}\nOwner Nonce: ${tel.txCount}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = brand.emerald,
            )
        }
        state.lastVerifiedTx?.let { tx ->
            Text(
                text = "Last Verified Tx: ${tx.txHash}\nStatus: ${tx.statusLabel} • Block: ${tx.blockNumber ?: 0}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = brand.cyan,
            )
        }
        Button(
            onClick = onRefreshMonitor,
            enabled = !state.isBusy,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("refresh_live_base_monitor_btn"),
        ) {
            Text(if (state.isBusy) "Querying Base RPC..." else "Refresh Live Base Mainnet RPC Telemetry")
        }
    }
}

@Composable
internal fun SharedProjectRegistryModule(
    state: AiDevCenterUiState,
    onSyncProjectsToIpLiquidator: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    AiDevCard(
        title = "Shared Project & Asset Registry (Dev Studio <-> IP-LIQUIDATOR)",
        badge = "${state.sharedProjectAssets.size} PROJECTS",
    ) {
        Text(
            text = "Connects Dev Studio source files, versions, commits, build reports, and smart contracts directly to IP-LIQUIDATOR ownership and valuation records.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
            onClick = onSyncProjectsToIpLiquidator,
            enabled = state.isOwnerEditMode && !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("sync_dev_projects_ip_liquidator_btn"),
        ) {
            Text(
                if (state.isOwnerEditMode) {
                    "Sync Dev Studio Projects to IP-LIQUIDATOR"
                } else {
                    "Owner-Side Mode Required to Sync"
                },
            )
        }
    }

    state.sharedProjectAssets.forEachIndexed { idx, proj ->
        AiDevCard(
            title = proj.projectTitle,
            badge = if (proj.isLinkedToIpLiquidator) "IP-LINKED" else "STAGED",
            borderAlpha = if (proj.isLinkedToIpLiquidator) 0.55f else 0.25f,
            modifier = Modifier.testTag("shared_project_card_$idx"),
        ) {
            Text(
                text = "Owner: ${proj.owner} • Lead Agent: ${proj.creatorAgent}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = brand.emerald,
            )
            Text(
                text = "Version: ${proj.versionTag} (${proj.commitCount} commits, ${proj.latestCommitHash}) • Builds: ${proj.buildPassCount}/${proj.buildTotalCount} (${proj.lastBuildStatus})",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = "Valuation: \$${String.format(Locale.US, "%,.0f", proj.declaredValuationUsd)} • IP Docket: ${proj.ipLiquidatorAssetId ?: "Pending Sync"} (${proj.ipLiquidatorStatus})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = brand.cyan,
            )
            Text(
                text = "Source Files (${proj.sourceFilePaths.size}): ${proj.sourceFilePaths.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (proj.smartContractNames.isNotEmpty()) {
                Text(
                    text = "Contracts: ${proj.smartContractNames.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.violet,
                )
            }
        }
    }
}

@Composable
internal fun NativeAnalyticsModule(
    state: AiDevCenterUiState,
) {
    val brand = LocalAnikaBrandColors.current
    val analytics = state.nativeAnalytics
    AiDevCard(
        title = "Native Analytics — Usage, Engagement, Wallet & IP Accounting",
        badge = if (analytics?.walletConnected == true) "WALLET LIVE" else "LIVE LOCAL TELEMETRY",
    ) {
        if (analytics == null) {
            Text(
                text = "Aggregating usage, social engagement, wallet telemetry, and IP-LIQUIDATOR valuations…",
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            Text(
                text = "Usage & Dev Studio Telemetry:\n" +
                    "• Source Files: ${analytics.devWorkspaceFilesCount} • Repo Commits: ${analytics.devRepoCommitsCount}\n" +
                    "• Tool Runs: ${analytics.devToolsExecutionCount} • Builds Passed/Failed: ${analytics.buildsPassedCount}/${analytics.buildsFailedCount}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text = "Audience Engagement & Ad Attribution:\n" +
                    "• Followers: ${String.format(Locale.US, "%,d", analytics.socialCombinedFollowers)} • Views: ${String.format(Locale.US, "%,d", analytics.socialCombinedViews)}\n" +
                    "• Shares/Comments/Saves: ${String.format(Locale.US, "%,d", analytics.socialEngagementEvents)}\n" +
                    "• Ad Spend: \$${String.format(Locale.US, "%,.2f", analytics.adTrackedSpendUsd)} • Attributed Revenue: \$${String.format(Locale.US, "%,.2f", analytics.adAttributedRevenueUsd)}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = brand.violet,
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text = "Base 8453 Wallet & IP-LIQUIDATOR Accounting:\n" +
                    "• Chain ${analytics.baseChainId} Block #${analytics.baseBlockNumber} • ETH/USD: \$${String.format(Locale.US, "%.2f", analytics.ethUsdPrice)}\n" +
                    "• IP-LIQUIDATOR Verified Valuation: \$${String.format(Locale.US, "%,.0f", analytics.totalIpLiquidatorValuationUsd)}\n" +
                    "• Shared Dev Studio Project Valuation: \$${String.format(Locale.US, "%,.0f", analytics.totalDevProjectValuationUsd)} (${analytics.linkedProjectsCount} linked)",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = brand.emerald,
            )
        }
    }
}

