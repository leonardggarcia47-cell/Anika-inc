package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Build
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VerifiedAssetRecord
import com.example.nexus.CdpConnectionState
import com.example.nexus.NexusToolboxTab
import com.example.nexus.NexusToolboxUiState
import com.example.ui.components.AnimatedAssetStatusBadge
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.ContractTemplateType
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NexusToolboxScreen(
    state: NexusToolboxUiState,
    onSelectTab: (NexusToolboxTab) -> Unit,
    onSelectWorkspace: (String) -> Unit,
    onRefreshStatus: () -> Unit,
    onCompileWorkspace: (
        workspaceId: String,
        template: ContractTemplateType,
        contractName: String,
        symbol: String,
        bytecode: String,
        maxGasGwei: Double,
        linkedIpAsset: VerifiedAssetRecord?,
    ) -> Unit,
    onRunSecurityScan: (String) -> Unit,
    onToggleFounderApproval: (String, Boolean) -> Unit,
    onDeployViaFactory: (String, Boolean) -> Unit,
    onVerifyDeploymentTx: (String) -> Unit,
    onRecordGasEstimate: (workspaceId: String, operationType: String, gasUnits: Long, notes: String) -> Unit,
    onConnectWallet: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onDismissMessages: () -> Unit,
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
            .testTag("nexus_toolbox_screen"),
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter)
                    .testTag("nexus_toolbox_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "nexus_hero_header") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth().testTag("nexus_toolbox_header"),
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Build,
                                        contentDescription = "Nexus Toolbox",
                                        tint = brand.cyan,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "NEXUS TOOLBOX • BASE MAINNET (8453)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = brand.cyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                IconButton(
                                    onClick = onRefreshStatus,
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("nexus_refresh_status_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Refresh CDP and Base Mainnet Status",
                                        tint = brand.emerald,
                                    )
                                }
                            }

                            Text(
                                text = "Anika Smart Contract Factory & Workspaces",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AnimatedAssetStatusBadge(
                                    label = "Workspaces: ${state.workspaces.size}",
                                    accentColor = brand.cyan,
                                    containerColor = brand.cyanContainer,
                                    forceStatusMotion = true,
                                )
                                AnimatedAssetStatusBadge(
                                    label = "CDP: ${state.cdpConnectionState.badgeText}",
                                    accentColor = if (state.cdpConnectionState == CdpConnectionState.CREDENTIALS_CONFIGURED) {
                                        brand.emerald
                                    } else {
                                        brand.amber
                                    },
                                    containerColor = if (state.cdpConnectionState == CdpConnectionState.CREDENTIALS_CONFIGURED) {
                                        brand.emeraldContainer
                                    } else {
                                        brand.amberContainer
                                    },
                                    forceStatusMotion = true,
                                )
                            }

                            Text(
                                text = state.cdpCredentialNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            val blockText = if (state.baseBlockNumber > 0L) "#${state.baseBlockNumber}" else "Base 8453"
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Network: Base Mainnet • Block %s • Gas %.4f gwei • Wallet: %s",
                                    blockText,
                                    state.baseGasGwei,
                                    state.connectedWalletAddress?.let { "${it.take(8)}…${it.takeLast(4)}" } ?: "Connect Coinbase Wallet",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item(key = "workspace_selector") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Base Mainnet Workspaces (${state.workspaces.size}/12)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("nexus_workspace_selector_row"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.workspaces.forEach { ws ->
                                    val selected = ws.id == state.selectedWorkspace?.id
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectWorkspace(ws.id) },
                                        label = {
                                            Text(
                                                text = "${ws.workspaceNumber.toString().padStart(2, '0')} • ${ws.name}",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("nexus_ws_chip_${ws.workspaceNumber}"),
                                    )
                                }
                            }
                            state.selectedWorkspace?.let { ws ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${ws.division} • IP: ${ws.linkedIpAssetTitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = brand.emerald,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AnimatedAssetStatusBadge(
                                        label = if (ws.deploymentStatus == "VERIFIED" || ws.securityStatus == "VERIFIED") {
                                            "VERIFIED"
                                        } else {
                                            "STAGED"
                                        },
                                        accentColor = if (ws.deploymentStatus == "VERIFIED" || ws.securityStatus == "VERIFIED") {
                                            brand.emerald
                                        } else {
                                            brand.amber
                                        },
                                        containerColor = if (ws.deploymentStatus == "VERIFIED" || ws.securityStatus == "VERIFIED") {
                                            brand.emeraldContainer
                                        } else {
                                            brand.amberContainer
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "module_tabs") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().testTag("nexus_toolbox_tabs"),
                    ) {
                        NexusToolboxTab.entries.forEach { tab ->
                            FilterChip(
                                selected = state.activeTab == tab,
                                onClick = { onSelectTab(tab) },
                                label = { Text("${tab.title} (${tab.shortBadge})") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("nexus_tab_${tab.name.lowercase(Locale.US)}"),
                            )
                        }
                    }
                }

                val activeWs = state.selectedWorkspace
                if (activeWs != null) {
                    item(key = "active_module_${state.activeTab.name}_${activeWs.id}") {
                        when (state.activeTab) {
                            NexusToolboxTab.CONTRACT_STUDIO -> ContractStudioModuleSection(
                                state = state,
                                workspace = activeWs,
                                onCompileWorkspace = onCompileWorkspace,
                                onCopyText = onCopyText,
                            )

                            NexusToolboxTab.SECURITY_LAB -> SecurityLabModuleSection(
                                state = state,
                                workspace = activeWs,
                                checks = state.securityChecks.filter { it.workspaceId == activeWs.id },
                                onRunSecurityScan = onRunSecurityScan,
                            )

                            NexusToolboxTab.DEPLOYMENT_MANAGEMENT -> DeploymentManagementModuleSection(
                                state = state,
                                workspace = activeWs,
                                deployments = state.deployments,
                                onToggleFounderApproval = onToggleFounderApproval,
                                onDeployViaFactory = onDeployViaFactory,
                                onVerifyDeploymentTx = onVerifyDeploymentTx,
                                onConnectWallet = onConnectWallet,
                            )

                            NexusToolboxTab.GASLESS_CENTER -> GaslessCenterModuleSection(
                                state = state,
                                workspace = activeWs,
                                ledgerEntries = state.gasLedger,
                                onRecordGasEstimate = onRecordGasEstimate,
                            )
                        }
                    }
                }
            }
        }
    }
}
