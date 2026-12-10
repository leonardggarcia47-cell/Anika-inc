package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.*
import com.example.nexus.UniversalAssetCenterUiState
import com.example.ui.AnikaViewModel

@Composable
fun UniversalAssetTransferDialog(
    state: UniversalAssetCenterUiState,
    viewModel: AnikaViewModel,
    modifier: Modifier = Modifier,
) {
    val asset = state.activeTransferAsset ?: return
    AlertDialog(
        onDismissRequest = { viewModel.closeTransferDialog() },
        modifier = modifier.testTag("uam_transfer_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.Send,
                contentDescription = "Transfer Asset",
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = "Initiate Asset Transfer",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Target Asset Info Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = asset.assetName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "ID: ${asset.universalAssetId} • Type: ${asset.assetType}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            text = "Origin: ${asset.originApplication} • Custody: ${asset.currentCustodyLocation}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = "Valuation: $${"%,.2f".format(asset.ownerDeclaredValuationUsd)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                // Transfer Category Picker
                Text("Movement Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssetTransferCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = state.selectedTransferCategory == cat,
                            onClick = { viewModel.setTransferCategory(cat) },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("uam_cat_${cat.name.lowercase()}"),
                        )
                    }
                }

                Text(
                    text = state.selectedTransferCategory.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Category-Specific Fields
                when (state.selectedTransferCategory) {
                    AssetTransferCategory.INTERNAL_MOVEMENT -> {
                        OutlinedTextField(
                            value = state.transferDestinationInput,
                            onValueChange = { viewModel.setTransferDestinationInput(it) },
                            label = { Text("Destination App / Workspace") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("uam_input_destination"),
                            singleLine = true,
                        )
                    }
                    AssetTransferCategory.EXTERNAL_DIGITAL_TRANSFER -> {
                        OutlinedTextField(
                            value = state.transferDestinationInput,
                            onValueChange = { viewModel.setTransferDestinationInput(it) },
                            label = { Text("Base Mainnet Wallet (0x...)") },
                            supportingText = { Text("Dispatches to Base Mainnet (Chain ID 8453)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("uam_input_destination"),
                            singleLine = true,
                        )
                    }
                    AssetTransferCategory.LEGAL_RIGHTS_TRANSFER -> {
                        OutlinedTextField(
                            value = state.transferDestinationInput,
                            onValueChange = { viewModel.setTransferDestinationInput(it) },
                            label = { Text("Grantee / Assignee Corporate Entity") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("uam_input_destination"),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = state.legalConsiderationInput,
                            onValueChange = { viewModel.setLegalConsideration(it) },
                            label = { Text("Consideration (USD)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("uam_input_consideration"),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = state.legalRoyaltyInput,
                            onValueChange = { viewModel.setLegalRoyalty(it) },
                            label = { Text("Royalty Interest (%)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("uam_input_royalty"),
                            singleLine = true,
                        )
                    }
                }

                // Authorization Banner
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "Signed by leonardg.base.eth • SHA-256 Receipt Generated",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                state.errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { viewModel.executeActiveTransfer() },
                enabled = !state.isLoading,
                modifier = Modifier.testTag("uam_transfer_dialog_confirm"),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Confirm Transfer")
            }
        },
        dismissButton = {
            TextButton(
                onClick = { viewModel.closeTransferDialog() },
                modifier = Modifier.testTag("uam_transfer_dialog_cancel"),
            ) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun UniversalAssetReceiptDialog(
    receipt: UniversalTransferReceiptEntity?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (receipt == null) return
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag("uam_receipt_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.ReceiptLong,
                contentDescription = "Transfer Receipt",
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = "Transfer Settlement Receipt",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Receipt ID: ${receipt.receiptId}", style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace)
                Text("Asset: ${receipt.assetTitle}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text("Movement: ${receipt.movementCategory}", style = MaterialTheme.typography.bodySmall)
                Text("From: ${receipt.sourceNode} -> To: ${receipt.destinationNode}", style = MaterialTheme.typography.bodySmall)
                Text("Signer: ${receipt.verifiedSigner}", style = MaterialTheme.typography.bodySmall)
                Text("Timestamp: ${receipt.blockOrTimestampUtc}", style = MaterialTheme.typography.bodySmall)

                Divider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Digest SHA-256:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = receipt.transferDigestSha256,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("uam_receipt_close_button"),
            ) {
                Text("Done")
            }
        },
    )
}

@Composable
fun RegisterUniversalAssetDialog(
    state: UniversalAssetCenterUiState,
    viewModel: AnikaViewModel,
    modifier: Modifier = Modifier,
) {
    if (!state.isRegisterAssetDialogVisible) return

    var assetName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(AssetClassificationType.MUSIC_AUDIO) }
    var originApp by remember { mutableStateOf("META_MUSE") }
    var fileOrRef by remember { mutableStateOf("ipfs://bafybeicg.../master.wav") }
    var declaredValuation by remember { mutableStateOf("50000.0") }

    AlertDialog(
        onDismissRequest = { viewModel.closeRegisterAssetDialog() },
        modifier = modifier.testTag("uam_register_dialog"),
        title = {
            Text(
                text = "Register New Ecosystem Asset",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = assetName,
                    onValueChange = { assetName = it },
                    label = { Text("Asset Title / Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("uam_register_name_input"),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = originApp,
                    onValueChange = { originApp = it },
                    label = { Text("Origin Application / Workstation") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = fileOrRef,
                    onValueChange = { fileOrRef = it },
                    label = { Text("Storage / Smart Contract URI") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = declaredValuation,
                    onValueChange = { declaredValuation = it },
                    label = { Text("Owner-Declared Valuation (USD)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("uam_register_valuation_input"),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (assetName.isNotBlank()) {
                        viewModel.registerUniversalAsset(
                            name = assetName.trim(),
                            type = selectedType,
                            originApp = originApp.trim(),
                            fileOrContractRef = fileOrRef.trim(),
                            declaredValuationUsd = declaredValuation.toDoubleOrNull() ?: 0.0,
                        )
                    }
                },
                enabled = assetName.isNotBlank() && !state.isLoading,
                modifier = Modifier.testTag("uam_register_confirm_button"),
            ) {
                Text("Register Asset")
            }
        },
        dismissButton = {
            TextButton(
                onClick = { viewModel.closeRegisterAssetDialog() },
                modifier = Modifier.testTag("uam_register_cancel_button"),
            ) {
                Text("Cancel")
            }
        },
    )
}
