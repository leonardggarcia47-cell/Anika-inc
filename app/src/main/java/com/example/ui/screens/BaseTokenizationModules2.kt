package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SmartContractArtifactEntity
import com.example.data.model.SmartContractEntity
import com.example.nexus.BaseTokenizationUiState
import com.example.nexus.ContractFactoryCategory
import com.example.wallet.LeonardContractSpec

@Composable
fun ContractStudioTabSection(
    state: BaseTokenizationUiState,
    onGenerateContract: (
        category: ContractFactoryCategory,
        name: String,
        symbol: String,
        objective: String,
        ownerAddress: String,
        useAiEnhancement: Boolean,
    ) -> Unit,
    onRunElevenGateLab: (contractId: String) -> Unit,
    onDeployContract: (
        name: String,
        type: String,
        address: String,
        chainId: Long,
        abiSummary: String,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    var selectedCategory by remember { mutableStateOf(ContractFactoryCategory.ERC721) }
    var contractName by remember { mutableStateOf("AnikaCatalogIpNft") }
    var symbol by remember { mutableStateOf("ANIKA721") }
    var objective by remember { mutableStateOf("Base 8453 catalog deed with EIP-2981 royalty enforcement and provenance hash") }
    var useAiEnhancement by remember { mutableStateOf(true) }

    // Active artifact
    val activeArtifact = remember(state.contractArtifacts, state.selectedArtifactId) {
        state.contractArtifacts.find { it.id == state.selectedArtifactId }
            ?: state.contractArtifacts.firstOrNull()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
            .testTag("contract_studio_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Contract Generator Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(12.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.DeveloperBoard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "OpenZeppelin Base Contract Factory",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                // Category Chips
                Text(
                    text = "Contract Blueprint Category:",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ContractFactoryCategory.values().forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                contractName = cat.defaultContractName
                                symbol = cat.defaultSymbol
                            },
                            label = { Text(cat.label, fontSize = 12.sp) },
                            modifier = Modifier.testTag("cat_chip_${cat.name.lowercase()}"),
                        )
                    }
                }

                // Inputs
                OutlinedTextField(
                    value = contractName,
                    onValueChange = { contractName = it },
                    label = { Text("Contract Name (Solidity Identifier)") },
                    modifier = Modifier.fillMaxWidth().testTag("contract_name_input"),
                    singleLine = true,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = symbol,
                        onValueChange = { symbol = it },
                        label = { Text("Symbol / Tag") },
                        modifier = Modifier.weight(1f).testTag("contract_symbol_input"),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = "8453 (Base)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Chain ID") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }

                OutlinedTextField(
                    value = objective,
                    onValueChange = { objective = it },
                    label = { Text("Contract Objective & Governance Policy") },
                    modifier = Modifier.fillMaxWidth().testTag("contract_objective_input"),
                    maxLines = 2,
                )

                // AI Enhancement Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "AI Optimization & Audit Synthesis",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                text = "Applies calldata packing & reentrancy guard patterns",
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                            )
                        }
                    }
                    Switch(
                        checked = useAiEnhancement,
                        onCheckedChange = { useAiEnhancement = it },
                        modifier = Modifier.testTag("ai_enhancement_switch"),
                    )
                }

                // Generate Button
                Button(
                    onClick = {
                        onGenerateContract(
                            selectedCategory,
                            contractName,
                            symbol,
                            objective,
                            state.validatorAddress,
                            useAiEnhancement,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("generate_contract_bundle_button"),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Filled.Code, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate Smart Contract Bundle", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 11-Gate Testing Lab & Artifact Section
        if (activeArtifact != null) {
            ContractArtifactLabCard(
                artifact = activeArtifact,
                state = state,
                onRunElevenGateLab = onRunElevenGateLab,
                onDeployContract = onDeployContract,
            )
        }
    }
}

@Composable
fun ContractArtifactLabCard(
    artifact: SmartContractArtifactEntity,
    state: BaseTokenizationUiState,
    onRunElevenGateLab: (contractId: String) -> Unit,
    onDeployContract: (
        name: String,
        type: String,
        address: String,
        chainId: Long,
        abiSummary: String,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var selectedCodeTab by remember { mutableIntStateOf(0) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("contract_artifact_lab_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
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
                Column {
                    Text(
                        text = artifact.contractName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "${artifact.contractType} • ${artifact.symbolOrTag}",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (artifact.testingLabScore >= 11) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                ) {
                    Text(
                        text = "${artifact.testingLabScore}/11 GATES ${artifact.testingLabStatus}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = if (artifact.testingLabScore >= 11) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        ),
                    )
                }
            }

            Text(
                text = "Predicted Base Address: ${artifact.predictedAddress}",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                ),
            )

            // Lab Action
            Button(
                onClick = { onRunElevenGateLab(artifact.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("run_11_gate_lab_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                ),
                shape = RoundedCornerShape(8.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Run 11-Gate Testing Lab Suite", fontWeight = FontWeight.Bold)
            }

            // Gates List
            if (state.lastElevenGateResults.isNotEmpty()) {
                Text(
                    text = "11-Gate Security & Compliance Verification:",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            RoundedCornerShape(8.dp),
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.lastElevenGateResults.forEach { gate ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (gate.status == "PASS" || gate.status.contains("PASS")) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.Warning
                                },
                                contentDescription = null,
                                tint = if (gate.status == "PASS" || gate.status.contains("PASS")) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Gate ${gate.gateNumber}: ${gate.gateTitle}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = gate.status,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                ),
                            )
                        }
                    }
                }
            }

            // Code Preview Tabs
            TabRow(
                selectedTabIndex = selectedCodeTab,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Tab(
                    selected = selectedCodeTab == 0,
                    onClick = { selectedCodeTab = 0 },
                    text = { Text("Solidity Source") },
                )
                Tab(
                    selected = selectedCodeTab == 1,
                    onClick = { selectedCodeTab = 1 },
                    text = { Text("ABI JSON") },
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            ) {
                Box(modifier = Modifier.padding(8.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        text = if (selectedCodeTab == 0) artifact.soliditySource else artifact.abiJson,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                    )
                }
            }

            // Deploy to Base Registry Button
            Button(
                onClick = {
                    onDeployContract(
                        artifact.contractName,
                        artifact.contractType,
                        artifact.predictedAddress,
                        8453L,
                        "ERC-721/1155 Base 8453 artifact deployed from Anika Studio",
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("deploy_contract_to_base_button"),
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Filled.Layers, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Register & Deploy to Base Registry", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ContractOperationsTabSection(
    state: BaseTokenizationUiState,
    onUpdateContractOperation: (
        address: String,
        isVerified: Boolean,
        abiSummary: String,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("contract_operations_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Section 1: Verified Base Mainnet Infrastructure Contracts
        Text(
            text = "Verified Base Mainnet Contracts (Chain ID 8453)",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    text = "Core Ecosystem Contracts",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
            items(state.verifiedBaseContracts, key = { it.id }) { spec ->
                VerifiedContractCard(
                    spec = spec,
                    onCopyAddress = { addr ->
                        clipboard.setText(AnnotatedString(addr))
                    },
                    onOpenBaseScan = { addr ->
                        runCatching {
                            val url = "https://basescan.org/address/$addr"
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    },
                )
            }

            if (state.smartContracts.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "User Deployed Base Smart Contracts",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
                items(state.smartContracts, key = { it.id }) { contract ->
                    DeployedSmartContractCard(
                        contract = contract,
                        onToggleVerify = {
                            onUpdateContractOperation(
                                contract.address,
                                !contract.isVerified,
                                contract.abiSummary,
                            )
                        },
                        onCopyAddress = { addr ->
                            clipboard.setText(AnnotatedString(addr))
                        },
                        onOpenBaseScan = { addr ->
                            runCatching {
                                val url = "https://basescan.org/address/$addr"
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun VerifiedContractCard(
    spec: LeonardContractSpec,
    onCopyAddress: (String) -> Unit,
    onOpenBaseScan: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("verified_contract_card_${spec.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(10.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = spec.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = spec.standard,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = spec.description,
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = spec.address,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                ),
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = { onCopyAddress(spec.address) },
                    modifier = Modifier.testTag("copy_address_${spec.id}"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy", fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onOpenBaseScan(spec.address) },
                    modifier = Modifier.testTag("verified_contract_basescan_${spec.id}"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("BaseScan", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun DeployedSmartContractCard(
    contract: SmartContractEntity,
    onToggleVerify: () -> Unit,
    onCopyAddress: (String) -> Unit,
    onOpenBaseScan: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("deployed_contract_card_${contract.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(10.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = contract.contractName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (contract.isVerified) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = if (contract.isVerified) "VERIFIED" else "UNVERIFIED",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Type: ${contract.contractType} • Chain: ${contract.chainId}",
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = contract.address,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                ),
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onToggleVerify,
                    modifier = Modifier.testTag("contract_verify_toggle_${contract.id}"),
                ) {
                    Text(if (contract.isVerified) "Mark Unverified" else "Mark Verified", fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onOpenBaseScan(contract.address) },
                    modifier = Modifier.testTag("deployed_contract_basescan_${contract.id}"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("BaseScan", fontSize = 12.sp)
                }
            }
        }
    }
}
