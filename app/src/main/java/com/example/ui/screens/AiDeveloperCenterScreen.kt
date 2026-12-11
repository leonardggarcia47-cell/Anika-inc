package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiDevCenterSection
import com.example.nexus.AiDevCenterUiState
import com.example.nexus.ContractFactoryCategory
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.LeonardGarciaRegistry

@Composable
fun AiDeveloperCenterScreen(
    state: AiDevCenterUiState,
    onSelectSection: (AiDevCenterSection) -> Unit,
    onSelectWorkspaceFile: (String) -> Unit,
    onSelectContract: (String) -> Unit,
    onExecuteTool: (toolId: String, inputArg: String, agent: String) -> Unit,
    onGenerateAiCode: (kind: String, specification: String, agent: String) -> Unit,
    onBuildCustomTool: (objective: String, useAi: Boolean) -> Unit,
    onInspectContracts: () -> Unit,
    onGenerateContract: (ContractFactoryCategory, String, String, String, Boolean) -> Unit,
    onRunElevenGateLab: (String) -> Unit,
    onDeployContractWithWallet: (String) -> Unit,
    onVerifyContractReceipt: (String) -> Unit,
    onDiscoverBroadcastAssets: () -> Unit,
    onToggleBroadcastCandidate: (String) -> Unit,
    onStageBroadcastBatch: (String) -> Unit,
    onSignBroadcastWithWallet: (String) -> Unit,
    onVerifyBroadcastReceipt: (String) -> Unit,
    onCreateCycleTask: (String, String, String) -> Unit,
    onAdvanceCycleStage: (String, Boolean) -> Unit,
    onRefreshBaseMonitor: () -> Unit,
    onConnectWallet: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onDismissMessages: () -> Unit,
    onToggleOwnerMode: (Boolean) -> Unit = {},
    onSyncSharedProjects: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.bannerMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            onDismissMessages()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier
            .fillMaxSize()
            .testTag("ai_dev_center_screen"),
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter)
                    .testTag("ai_dev_center_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "ai_dev_hero") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("ai_dev_center_header"),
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
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Filled.DeveloperBoard,
                                        contentDescription = "AI Developer & Base Engineering Center",
                                        tint = brand.cyan,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "AI DEVELOPER & BASE ENGINEERING CENTER",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = brand.cyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                IconButton(
                                    onClick = onRefreshBaseMonitor,
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("ai_dev_refresh_rpc_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Refresh Live Base RPC",
                                        tint = brand.emerald,
                                    )
                                }
                            }
                            Text(
                                text = "ANIKA NEXUS • 31 Tools • 7 Agents • 11-Gate Lab • Base 8453",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Custodian: ${LeonardGarciaRegistry.VALIDATOR_ENS} (${LeonardGarciaRegistry.VALIDATOR_ADDRESS.take(10)}…) • Wallet: ${if (state.connectedWalletAddress.isNullOrBlank()) "SIGNATURE GATE ARMED" else state.connectedWalletAddress.take(12) + "…"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = state.isOwnerEditMode,
                                    onClick = { onToggleOwnerMode(true) },
                                    label = { Text("Owner-Side Studio") },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("ai_dev_mode_owner"),
                                )
                                FilterChip(
                                    selected = !state.isOwnerEditMode,
                                    onClick = { onToggleOwnerMode(false) },
                                    label = { Text("Public Showcase") },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("ai_dev_mode_public"),
                                )
                            }
                            if (!state.isOwnerEditMode) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = brand.violetContainer,
                                    border = BorderStroke(1.dp, brand.violet),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ai_dev_public_showcase_banner"),
                                ) {
                                    Text(
                                        text = "Public Showcase Mode: projects & previews are visible while code generation, builds, and deploy controls remain owner-side.",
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
                                AiDevCenterSection.entries.forEach { sec ->
                                    FilterChip(
                                        selected = state.activeSection == sec,
                                        onClick = { onSelectSection(sec) },
                                        label = { Text("${sec.label} [${sec.shortBadge}]") },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("ai_dev_tab_${sec.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "ai_dev_active_module") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (state.activeSection) {
                            AiDevCenterSection.AGENT_WORKSPACE -> AgentWorkspaceModule(
                                state = state,
                                onCreateCycleTask = onCreateCycleTask,
                                onInspectContracts = onInspectContracts,
                            )
                            AiDevCenterSection.SOURCE_EXPLORER -> SourceExplorerModule(
                                state = state,
                                onSelectFile = onSelectWorkspaceFile,
                                onCopyText = onCopyText,
                            )
                            AiDevCenterSection.AI_CODE_GENERATOR -> AiCodeGeneratorModule(
                                state = state,
                                onGenerateAiCode = onGenerateAiCode,
                                onCopyText = onCopyText,
                            )
                            AiDevCenterSection.BUILD_AND_REPO -> BuildAndRepoToolsModule(
                                state = state,
                                onExecuteTool = onExecuteTool,
                            )
                            AiDevCenterSection.CONTRACT_FACTORY -> ContractFactoryModule(
                                state = state,
                                onInspectContracts = onInspectContracts,
                                onGenerateContract = onGenerateContract,
                                onSelectContract = onSelectContract,
                                onCopyText = onCopyText,
                            )
                            AiDevCenterSection.CONTRACT_TESTING_LAB -> ContractTestingLabModule(
                                state = state,
                                onRunElevenGateLab = onRunElevenGateLab,
                            )
                            AiDevCenterSection.BASE_DEPLOY_CENTER -> BaseDeployCenterModule(
                                state = state,
                                onConnectWallet = onConnectWallet,
                                onDeployWithWallet = onDeployContractWithWallet,
                                onVerifyReceipt = onVerifyContractReceipt,
                                onCopyText = onCopyText,
                            )
                            AiDevCenterSection.ASSET_BROADCAST_ENGINE -> AssetBroadcastEngineModule(
                                state = state,
                                onDiscoverAssets = onDiscoverBroadcastAssets,
                                onToggleCandidate = onToggleBroadcastCandidate,
                                onStageBatch = onStageBroadcastBatch,
                                onSignBroadcastWithWallet = onSignBroadcastWithWallet,
                                onVerifyBroadcastReceipt = onVerifyBroadcastReceipt,
                            )
                            AiDevCenterSection.TOOL_FACTORY_REGISTRY -> ToolFactoryRegistryModule(
                                state = state,
                                onBuildCustomTool = onBuildCustomTool,
                            )
                            AiDevCenterSection.AGENT_TASK_MANAGER -> AgentTaskManagerModule(
                                state = state,
                                onCreateCycleTask = onCreateCycleTask,
                                onAdvanceStage = onAdvanceCycleStage,
                            )
                            AiDevCenterSection.BUILD_DEPLOY_HISTORY -> BuildDeployHistoryModule(
                                state = state,
                            )
                            AiDevCenterSection.SECURITY_AUDIT_CENTER -> SecurityAuditCenterModule(
                                state = state,
                            )
                            AiDevCenterSection.LIVE_BASE_MONITOR -> LiveBaseMonitorModule(
                                state = state,
                                onRefreshMonitor = onRefreshBaseMonitor,
                            )
                            AiDevCenterSection.SHARED_PROJECT_REGISTRY -> SharedProjectRegistryModule(
                                state = state,
                                onSyncProjectsToIpLiquidator = onSyncSharedProjects,
                            )
                            AiDevCenterSection.NATIVE_ANALYTICS -> NativeAnalyticsModule(
                                state = state,
                            )
                        }
                    }
                }
            }
        }
    }
}
