package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.SmartContractSkillUiState
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.ContractTemplateType
import com.example.wallet.SmartContractDeploySkill
import java.util.Locale

@Composable
fun SmartContractDeploySkillCard(
    skillState: SmartContractSkillUiState,
    isCloudSignedIn: Boolean,
    onSelectTemplate: (ContractTemplateType) -> Unit,
    onUpdateDraft: (
        contractName: String?,
        symbolOrTag: String?,
        bytecodeHex: String?,
        goalInput: String?,
        maxGasGweiInput: String?,
    ) -> Unit,
    onSynthesizeSkill: (String) -> Unit,
    onRunPreflight: () -> Unit,
    onExecuteDeploy: () -> Unit,
    onSyncToCloud: (SmartContractDeploySkill) -> Unit,
    onPreviewSolidity: (title: String, body: String) -> Unit,
    onPreviewAbi: (title: String, abiJson: String) -> Unit,
    onCopyText: (label: String, value: String) -> Unit,
    onDismissFeedback: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val report = skillState.preflightReport
    val skill = skillState.activeSkill
    var showAdvancedBytecode by remember { mutableStateOf(false) }

    val statusColor = when {
        report.isReadyToDeploy -> brand.emerald
        !report.isValidBytecode || !report.isValidDeployer -> MaterialTheme.colorScheme.error
        else -> brand.amber
    }
    val statusContainer = when {
        report.isReadyToDeploy -> brand.emeraldContainer
        !report.isValidBytecode || !report.isValidDeployer -> MaterialTheme.colorScheme.errorContainer
        else -> brand.amberContainer
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_contract_skill_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(brand.emeraldContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = "Smart Contract Deployment Skill",
                            tint = brand.emerald,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "SMART CONTRACT DEPLOYMENT SKILL • BASE 8453",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                        )
                        Text(
                            text = skill.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Badge(
                    containerColor = statusContainer,
                    modifier = Modifier.testTag("contract_preflight_badge"),
                ) {
                    Text(
                        text = report.statusLabel,
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Text(
                text = skill.templateType.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ContractTemplateType.entries.forEach { template ->
                    FilterChip(
                        selected = skillState.selectedTemplate == template,
                        onClick = { onSelectTemplate(template) },
                        label = { Text(template.displayLabel) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("contract_template_chip_${template.shortCode}"),
                    )
                }
            }

            OutlinedTextField(
                value = skillState.goalInput,
                onValueChange = { onUpdateDraft(null, null, null, it, null) },
                label = { Text("AI Contract Skill Goal (Firebase AI Logic)") },
                placeholder = { Text("e.g. Deploy Garcia Sounds IP NFT contract under 0.05 gwei") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contract_skill_goal_input"),
            )

            Button(
                onClick = { onSynthesizeSkill(skillState.goalInput) },
                enabled = !skillState.isSynthesizing,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("synthesize_contract_skill_btn"),
            ) {
                if (skillState.isSynthesizing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Synthesizing Contract Skill...")
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Synthesize Contract Deploy Skill")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = skillState.contractNameInput,
                    onValueChange = { onUpdateDraft(it, null, null, null, null) },
                    label = { Text("Contract Name") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("contract_skill_name_input"),
                )
                OutlinedTextField(
                    value = skillState.symbolOrTagInput,
                    onValueChange = { onUpdateDraft(null, it, null, null, null) },
                    label = { Text("Symbol") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("contract_skill_symbol_input"),
                )
                OutlinedTextField(
                    value = skillState.maxGasGweiInput,
                    onValueChange = { onUpdateDraft(null, null, null, null, it) },
                    label = { Text("Max Gwei") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("contract_skill_max_gas_input"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onPreviewSolidity(skill.templateType.contractFileName, skill.solidityPreview) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("view_contract_solidity_btn"),
                ) {
                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(".sol Spec")
                }
                OutlinedButton(
                    onClick = { onPreviewAbi("${skill.contractName} ABI", skill.abiSummaryJson) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("view_contract_abi_btn"),
                ) {
                    Icon(Icons.Filled.DataObject, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ABI Spec")
                }
                OutlinedButton(
                    onClick = { showAdvancedBytecode = !showAdvancedBytecode },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_bytecode_editor_btn"),
                ) {
                    Text(if (showAdvancedBytecode) "Hide Hex" else "Edit Hex")
                }
            }

            if (showAdvancedBytecode || skillState.selectedTemplate == ContractTemplateType.CUSTOM_EVM_BYTECODE) {
                OutlinedTextField(
                    value = skillState.customBytecodeInput,
                    onValueChange = { onUpdateDraft(null, null, it, null, null) },
                    label = { Text("EVM Init Bytecode (0x...)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contract_skill_bytecode_input"),
                )
            }

            HorizontalDivider(color = brand.cardBorder)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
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
                                text = "PREDICTED CREATE ADDRESS (NONCE #${report.deployerNonce})",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                            )
                            Text(
                                text = report.predictedContractAddress,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("contract_predicted_address_text"),
                            )
                        }
                        IconButton(
                            onClick = { onCopyText("Predicted Contract Address", report.predictedContractAddress) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("copy_predicted_address_btn"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy predicted contract address")
                        }
                    }

                    Text(
                        text = String.format(
                            Locale.US,
                            "Bytecode: %d B • Est Gas: %,d • Cost: %s ETH ($%.4f)",
                            report.bytecodeBytes,
                            report.estimatedGasUnits,
                            report.estimatedDeployCostEth.toPlainString(),
                            report.estimatedDeployCostUsd,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    report.securityGuardrails.forEach { rule ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (report.isReadyToDeploy) Icons.Filled.CheckCircle else Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = if (report.isReadyToDeploy) brand.emerald else brand.cyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = rule,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    report.blockingIssues.forEach { issue ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = "Preflight warning",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = issue,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            if (!skillState.lastActionMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = skillState.lastActionMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.emerald,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissFeedback,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss contract skill status",
                                tint = brand.emerald,
                            )
                        }
                    }
                }
            }

            if (!skillState.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = skillState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissFeedback,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss contract skill error",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onRunPreflight,
                    enabled = !skillState.isRunningPreflight,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("run_contract_preflight_btn"),
                ) {
                    if (skillState.isRunningPreflight) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Run Preflight")
                }

                Button(
                    onClick = onExecuteDeploy,
                    enabled = !skillState.isDeploying,
                    modifier = Modifier
                        .weight(1.2f)
                        .minimumInteractiveComponentSize()
                        .testTag("execute_contract_skill_deploy_btn"),
                ) {
                    if (skillState.isDeploying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    } else {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Deploy Skill")
                }
            }

            if (isCloudSignedIn) {
                OutlinedButton(
                    onClick = { onSyncToCloud(skill) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("sync_contract_skill_cloud_btn"),
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Contract Skill to Firestore & Convey to Phone")
                }
            }
        }
    }
}
