package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NexusDeploymentRecordEntity
import com.example.data.model.NexusGasSponsorshipLedgerEntity
import com.example.data.model.NexusSecurityCheckEntity
import com.example.data.model.NexusWorkspaceEntity
import com.example.data.model.VerifiedAssetRecord
import com.example.nexus.CdpConnectionState
import com.example.nexus.NexusToolboxUiState
import com.example.ui.components.AnimatedAssetStatusBadge
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.ContractTemplateType
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContractStudioModuleSection(
    state: NexusToolboxUiState,
    workspace: NexusWorkspaceEntity,
    onCompileWorkspace: (
        workspaceId: String,
        template: ContractTemplateType,
        contractName: String,
        symbol: String,
        bytecode: String,
        maxGasGwei: Double,
        linkedIpAsset: VerifiedAssetRecord?,
    ) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val initialTemplate = ContractTemplateType.fromKeyOrNull(workspace.templateKey)
        ?: ContractTemplateType.ANIKA_ERC20_TOKEN

    var selectedTemplate by remember(workspace.id) { mutableStateOf(initialTemplate) }
    var contractName by remember(workspace.id) { mutableStateOf(workspace.contractName) }
    var symbolTag by remember(workspace.id) { mutableStateOf(workspace.symbolOrTag) }
    var bytecodeHex by remember(workspace.id) { mutableStateOf(workspace.bytecodeHex) }
    var maxGasInput by remember(workspace.id) { mutableStateOf(String.format(Locale.US, "%.4f", workspace.maxGasGwei)) }
    var selectedIpId by remember(workspace.id) { mutableStateOf(workspace.linkedIpAssetId) }
    var showAbi by remember(workspace.id) { mutableStateOf(false) }

    LaunchedEffect(workspace.templateKey, workspace.contractName, workspace.symbolOrTag) {
        ContractTemplateType.fromKeyOrNull(workspace.templateKey)?.let { selectedTemplate = it }
        contractName = workspace.contractName
        symbolTag = workspace.symbolOrTag
        bytecodeHex = workspace.bytecodeHex
    }

    val selectedIpAsset = remember(selectedIpId, state.ipLiquidatorAssets) {
        state.ipLiquidatorAssets.firstOrNull { it.id == selectedIpId }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("nexus_contract_studio_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = "Contract Studio",
                            tint = brand.cyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CONTRACT STUDIO • WS ${workspace.workspaceNumber.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelLarge,
                            color = brand.cyan,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    AnimatedAssetStatusBadge(
                        label = workspace.compileStatus,
                        accentColor = if (workspace.compileStatus == "VERIFIED") brand.emerald else brand.amber,
                        containerColor = if (workspace.compileStatus == "VERIFIED") brand.emeraldContainer else brand.amberContainer,
                    )
                }

                Text(
                    text = "Select smart contract blueprint & bind IP-LIQUIDATOR asset before compiling EVM init bytecode for Base Mainnet (8453).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = "Smart Contract Template",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().testTag("nexus_template_chips"),
                ) {
                    ContractTemplateType.entries.forEach { tmpl ->
                        FilterChip(
                            selected = selectedTemplate == tmpl,
                            onClick = {
                                selectedTemplate = tmpl
                                contractName = tmpl.defaultContractName
                                symbolTag = tmpl.defaultSymbolOrTag
                                bytecodeHex = tmpl.defaultBytecodeHex
                            },
                            label = { Text(tmpl.displayLabel) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("nexus_template_${tmpl.shortCode.lowercase(Locale.US)}"),
                        )
                    }
                }

                if (state.ipLiquidatorAssets.isNotEmpty()) {
                    Text(
                        text = "Linked IP-LIQUIDATOR Asset: ${selectedIpAsset?.title ?: workspace.linkedIpAssetTitle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = brand.emerald,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.ipLiquidatorAssets.take(6).forEach { asset ->
                            FilterChip(
                                selected = selectedIpId == asset.id,
                                onClick = { selectedIpId = asset.id },
                                label = { Text(asset.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("nexus_ip_link_${asset.id}"),
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Linked IP-LIQUIDATOR Record: ${workspace.linkedIpAssetTitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlinedTextField(
                    value = contractName,
                    onValueChange = { contractName = it },
                    label = { Text("Solidity Contract Identifier") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("nexus_contract_name_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = symbolTag,
                        onValueChange = { symbolTag = it },
                        label = { Text("Symbol / Tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("nexus_symbol_input"),
                    )
                    OutlinedTextField(
                        value = maxGasInput,
                        onValueChange = { maxGasInput = it },
                        label = { Text("Max Gas (gwei)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("nexus_max_gas_input"),
                    )
                }

                OutlinedTextField(
                    value = bytecodeHex,
                    onValueChange = { bytecodeHex = it },
                    label = { Text("EVM Init Bytecode (0x hex)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("nexus_bytecode_input"),
                )

                Button(
                    onClick = {
                        onCompileWorkspace(
                            workspace.id,
                            selectedTemplate,
                            contractName,
                            symbolTag,
                            bytecodeHex,
                            maxGasInput.toDoubleOrNull() ?: 0.05,
                            selectedIpAsset,
                        )
                    },
                    enabled = !state.isCompiling,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("nexus_compile_contract_btn"),
                ) {
                    Text(if (state.isCompiling) "Compiling & Running Preflight..." else "Compile Template & Verify Bytecode")
                }

                state.lastPreflightReport?.let { report ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().testTag("nexus_preflight_summary"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Compiler Preflight: ${report.statusLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (report.isReadyToDeploy) brand.emerald else brand.amber,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Init Size: ${report.bytecodeBytes} bytes • Est Gas: ${report.estimatedGasUnits} units @ ${String.format(Locale.US, "%.4f", report.currentGasGwei)} gwei",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = "Predicted Base Address: ${report.predictedContractAddress}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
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
                        text = if (showAbi) "Generated ABI JSON" else "Solidity Source Preview",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Row {
                        OutlinedButton(
                            onClick = { showAbi = !showAbi },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("nexus_toggle_abi_btn"),
                        ) {
                            Text(if (showAbi) "Show Solidity" else "Show ABI")
                        }
                        IconButton(
                            onClick = {
                                val text = if (showAbi) workspace.abiJson else workspace.solidityPreview
                                onCopyText(if (showAbi) "ABI JSON" else "Solidity Source", text)
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy code preview")
                        }
                    }
                }
                Text(
                    text = if (showAbi) workspace.abiJson else workspace.solidityPreview,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun SecurityLabModuleSection(
    state: NexusToolboxUiState,
    workspace: NexusWorkspaceEntity,
    checks: List<NexusSecurityCheckEntity>,
    onRunSecurityScan: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("nexus_security_lab_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = "Security Lab",
                            tint = brand.cyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SECURITY LAB • VALIDATION PIPELINE",
                            style = MaterialTheme.typography.labelLarge,
                            color = brand.cyan,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    AnimatedAssetStatusBadge(
                        label = workspace.securityStatus,
                        accentColor = if (workspace.securityStatus == "VERIFIED") brand.emerald else brand.amber,
                        containerColor = if (workspace.securityStatus == "VERIFIED") brand.emeraldContainer else brand.amberContainer,
                    )
                }
                Text(
                    text = "Validates Base Mainnet (8453) replay protection, immutable treasury pinning, EIP-170 bytecode limits, dangerous opcode patterns, gas policy, and Coinbase Smart Contract Factory allowlisting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { onRunSecurityScan(workspace.id) },
                    enabled = !state.isRunningSecurity,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("nexus_run_security_scan_btn"),
                ) {
                    Text(if (state.isRunningSecurity) "Running Security Pipeline..." else "Run 6-Gate Security Validation on ${workspace.contractName}")
                }
            }
        }

        if (checks.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "No security audit checks recorded yet for WS ${workspace.workspaceNumber}. Run Security Validation above to generate an audit trail.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        } else {
            checks.forEach { check ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (check.passed) brand.emerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("nexus_sec_check_${check.checkCode.lowercase(Locale.US)}"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = if (check.passed) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                    contentDescription = if (check.passed) "Passed check" else "Failed check",
                                    tint = if (check.passed) brand.emerald else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = check.checkTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            AnimatedAssetStatusBadge(
                                label = if (check.passed) "VERIFIED" else check.severity,
                                accentColor = if (check.passed) brand.emerald else MaterialTheme.colorScheme.error,
                                containerColor = if (check.passed) brand.emeraldContainer else MaterialTheme.colorScheme.errorContainer,
                            )
                        }
                        Text(
                            text = check.details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${check.checkCode} • ${check.verifiedAtUtc}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeploymentManagementModuleSection(
    state: NexusToolboxUiState,
    workspace: NexusWorkspaceEntity,
    deployments: List<NexusDeploymentRecordEntity>,
    onToggleFounderApproval: (String, Boolean) -> Unit,
    onDeployViaFactory: (String, Boolean) -> Unit,
    onVerifyDeploymentTx: (String) -> Unit,
    onConnectWallet: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var useSponsoredGasLedger by remember(workspace.id) { mutableStateOf(true) }
    val cdpReady = state.cdpConnectionState == CdpConnectionState.CREDENTIALS_CONFIGURED
    val readyToSign = workspace.compileStatus == "VERIFIED" &&
        workspace.securityStatus == "VERIFIED" &&
        workspace.founderApproved

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("nexus_deployment_factory_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.RocketLaunch,
                            contentDescription = "Deployment Management",
                            tint = brand.cyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "DEPLOYMENT MANAGEMENT • BASE MAINNET",
                            style = MaterialTheme.typography.labelLarge,
                            color = brand.cyan,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    AnimatedAssetStatusBadge(
                        label = workspace.deploymentStatus,
                        accentColor = if (workspace.deploymentStatus == "VERIFIED") brand.emerald else brand.amber,
                        containerColor = if (workspace.deploymentStatus == "VERIFIED") brand.emeraldContainer else brand.amberContainer,
                    )
                }

                Text(
                    text = "Factory: ${workspace.factoryName} (${workspace.factoryAddress})",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = "Predicted Address: ${workspace.predictedAddress.ifBlank { "Compile in Contract Studio first" }}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (cdpReady) brand.emeraldContainer else brand.amberContainer,
                    modifier = Modifier.fillMaxWidth().testTag("nexus_cdp_requirement_banner"),
                ) {
                    Text(
                        text = if (cdpReady) {
                            state.cdpCredentialNote
                        } else {
                            "Coinbase CDP: NOT CONNECTED (Credentials required in AI Studio Secrets: CDP_API_KEY_NAME & CDP_API_KEY_SECRET). Direct Coinbase Wallet factory signing remains available when gates pass."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cdpReady) brand.emerald else brand.amber,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                HorizontalDivider()

                GateCheckRow("1. Contract Studio Compiled", workspace.compileStatus == "VERIFIED")
                GateCheckRow("2. Security Lab Validated", workspace.securityStatus == "VERIFIED")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "3. Founder Approval Gate",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (workspace.founderApproved) {
                                "Approved by ${workspace.founderApprovedBy} • ${workspace.founderApprovedAtUtc}"
                            } else {
                                "Required before Coinbase Wallet signature can be requested."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = workspace.founderApproved,
                        onCheckedChange = { onToggleFounderApproval(workspace.id, it) },
                        modifier = Modifier.testTag("nexus_founder_approval_switch"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "4. Authorized Wallet Signature",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = state.connectedWalletAddress?.let { "Connected: $it" }
                                ?: "Wallet not connected. Connect Coinbase Wallet to sign.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.connectedWalletAddress.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onConnectWallet,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("nexus_connect_wallet_btn"),
                        ) {
                            Text("Connect")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Record in Gas Sponsorship Ledger",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Switch(
                        checked = useSponsoredGasLedger,
                        onCheckedChange = { useSponsoredGasLedger = it },
                        modifier = Modifier.testTag("nexus_use_gas_ledger_switch"),
                    )
                }

                Button(
                    onClick = { onDeployViaFactory(workspace.id, useSponsoredGasLedger) },
                    enabled = readyToSign && !state.isDeploying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("nexus_deploy_factory_btn"),
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        when {
                            state.isDeploying -> "Requesting Wallet Signature..."
                            !readyToSign -> "Complete Compile + Security + Founder Approval"
                            else -> "Sign & Deploy via Coinbase Smart Contract Factory"
                        }
                    )
                }
            }
        }

        Text(
            text = "Factory Deployment Ledger (${deployments.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        if (deployments.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "No Base Mainnet deployments submitted yet. Complete compilation, security checks, and Founder approval to authorize your first deployment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        } else {
            deployments.forEach { dep ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("nexus_dep_item_${dep.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${dep.contractName} • ${dep.workspaceName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            AnimatedAssetStatusBadge(
                                label = dep.status,
                                accentColor = if (dep.status == "VERIFIED") brand.emerald else brand.amber,
                                containerColor = if (dep.status == "VERIFIED") brand.emeraldContainer else brand.amberContainer,
                            )
                        }
                        Text(
                            text = "Factory: ${dep.factoryName} • CDP: ${dep.cdpStatusAtDeploy}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (dep.txHash.isNotBlank()) {
                            Text(
                                text = "Tx: ${dep.txHash}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            OutlinedButton(
                                onClick = { onVerifyDeploymentTx(dep.id) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Verify Receipt on Base RPC")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GateCheckRow(label: String, passed: Boolean) {
    val brand = LocalAnikaBrandColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        AnimatedAssetStatusBadge(
            label = if (passed) "VERIFIED" else "STAGED",
            accentColor = if (passed) brand.emerald else brand.amber,
            containerColor = if (passed) brand.emeraldContainer else brand.amberContainer,
        )
    }
}

@Composable
fun GaslessCenterModuleSection(
    state: NexusToolboxUiState,
    workspace: NexusWorkspaceEntity,
    ledgerEntries: List<NexusGasSponsorshipLedgerEntity>,
    onRecordGasEstimate: (workspaceId: String, operationType: String, gasUnits: Long, notes: String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var operationInput by remember(workspace.id) { mutableStateOf("FACTORY_CONTRACT_DEPLOY") }
    var gasUnitsInput by remember(workspace.id) { mutableStateOf("145000") }
    var notesInput by remember(workspace.id) { mutableStateOf("Sponsored gas ledger allocation for ${workspace.contractName}") }

    val totalGasUnits = remember(ledgerEntries) { ledgerEntries.sumOf { it.estimatedGasUnits } }
    val totalEth = remember(ledgerEntries) { ledgerEntries.sumOf { it.sponsoredEthAmount } }
    val totalUsd = remember(ledgerEntries) { ledgerEntries.sumOf { it.sponsoredUsdAmount } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("nexus_gasless_center_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocalGasStation,
                            contentDescription = "Gasless Center",
                            tint = brand.cyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "GASLESS CENTER • SPONSORSHIP LEDGER",
                            style = MaterialTheme.typography.labelLarge,
                            color = brand.cyan,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    AnimatedAssetStatusBadge(
                        label = state.cdpConnectionState.badgeText,
                        accentColor = if (state.cdpConnectionState == CdpConnectionState.CREDENTIALS_CONFIGURED) brand.emerald else brand.amber,
                        containerColor = if (state.cdpConnectionState == CdpConnectionState.CREDENTIALS_CONFIGURED) brand.emeraldContainer else brand.amberContainer,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Accounted Gas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("%,d units".format(Locale.US, totalGasUnits), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Ledger Cost (Base L2)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.US, "%.6f ETH ($%.4f)", totalEth, totalUsd),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.emerald,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = operationInput,
                    onValueChange = { operationInput = it },
                    label = { Text("Transaction Operation Type") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("nexus_gas_op_input"),
                )
                OutlinedTextField(
                    value = gasUnitsInput,
                    onValueChange = { gasUnitsInput = it },
                    label = { Text("Estimated Gas Units (Base 8453)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("nexus_gas_units_input"),
                )
                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    label = { Text("Accounting Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("nexus_gas_notes_input"),
                )

                Button(
                    onClick = {
                        onRecordGasEstimate(
                            workspace.id,
                            operationInput,
                            gasUnitsInput.toLongOrNull() ?: 120_000L,
                            notesInput,
                        )
                    },
                    enabled = !state.isEstimatingGas,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("nexus_record_gas_ledger_btn"),
                ) {
                    Text(if (state.isEstimatingGas) "Syncing Base Gas & Recording..." else "Record Sponsored Gas Entry to Room Ledger")
                }
            }
        }

        Text(
            text = "Transaction Accounting & Gas Sponsorship Ledger (${ledgerEntries.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )

        ledgerEntries.forEach { entry ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("nexus_gas_entry_${entry.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${entry.operationType} • ${entry.workspaceName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        AnimatedAssetStatusBadge(
                            label = entry.accountingStatus,
                            accentColor = if (entry.accountingStatus == "VERIFIED") brand.emerald else brand.amber,
                            containerColor = if (entry.accountingStatus == "VERIFIED") brand.emeraldContainer else brand.amberContainer,
                        )
                    }
                    Text(
                        text = String.format(
                            Locale.US,
                            "%,d gas @ %.4f gwei = %.7f ETH ($%.4f) • Paymaster: %s",
                            entry.estimatedGasUnits,
                            entry.gasPriceGwei,
                            entry.sponsoredEthAmount,
                            entry.sponsoredUsdAmount,
                            entry.paymasterStatus,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = entry.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Ref: ${entry.txReference} • ${entry.timestampUtc}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
