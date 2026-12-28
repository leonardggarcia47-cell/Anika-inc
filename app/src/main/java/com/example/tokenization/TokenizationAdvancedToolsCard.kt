package com.example.tokenization

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AnikaSeedData
import com.example.ui.theme.LocalAnikaBrandColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun TokenizationAdvancedToolsCard(
    defaultOwnerWallet: String,
    chainId: Long,
    onCopy: (label: String, value: String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onEnsureWriteAccess: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BaseIpStandardsBlueprintCard(chainId = chainId)
        Erc2981RoyaltyBuilderCard(
            defaultOwnerWallet = defaultOwnerWallet,
            chainId = chainId,
            onCopy = onCopy,
            onStatusMessage = onStatusMessage,
            onEnsureWriteAccess = onEnsureWriteAccess,
        )
        Erc6551TbaBuilderCard(
            chainId = chainId,
            onCopy = onCopy,
            onStatusMessage = onStatusMessage,
            onEnsureWriteAccess = onEnsureWriteAccess,
        )
        EasLegalWrapperBuilderCard(
            defaultOwnerWallet = defaultOwnerWallet,
            chainId = chainId,
            onCopy = onCopy,
            onStatusMessage = onStatusMessage,
            onEnsureWriteAccess = onEnsureWriteAccess,
        )
        Erc1155BatchMintBuilderCard(
            defaultOwnerWallet = defaultOwnerWallet,
            chainId = chainId,
            onCopy = onCopy,
            onStatusMessage = onStatusMessage,
            onEnsureWriteAccess = onEnsureWriteAccess,
        )
    }
}

@Composable
private fun BaseIpStandardsBlueprintCard(chainId: Long) {
    val brand = LocalAnikaBrandColors.current
    val layers = remember { TokenizationAdvancedToolsEngine.standardsBlueprintSummary() }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_standards_blueprint_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Build, contentDescription = null, tint = brand.violet)
                Column {
                    Text(
                        text = "Base IP Tokenization Stack (Chain $chainId)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Local ABI & schema builders with automatic module R/W gating",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.violet,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            layers.forEach { (title, description) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                    Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Erc2981RoyaltyBuilderCard(
    defaultOwnerWallet: String,
    chainId: Long,
    onCopy: (String, String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onEnsureWriteAccess: () -> Boolean,
) {
    val brand = LocalAnikaBrandColors.current
    val usd = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    var tokenContract by rememberSaveable { mutableStateOf(AnikaSeedData.IP_VAULT_ADDRESS) }
    var tokenId by rememberSaveable { mutableStateOf("1") }
    var receiverWallet by rememberSaveable { mutableStateOf(defaultOwnerWallet) }
    var salePriceUsd by rememberSaveable { mutableStateOf("10000") }
    var royaltyPercent by rememberSaveable { mutableStateOf("10.0") }
    var result by remember { mutableStateOf<Erc2981RoyaltyResult?>(null) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_erc2981_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Paid, contentDescription = null, tint = brand.emerald)
                Column {
                    Text("ERC-2981 Royalty Configurator", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Incoming creator royalties only • 0% paid out by creator", style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                }
            }
            OutlinedTextField(
                value = tokenContract,
                onValueChange = { tokenContract = it; errorText = null },
                label = { Text("IP Token Contract (0x...)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth().testTag("tool_erc2981_contract_input"),
            )
            OutlinedTextField(
                value = receiverWallet,
                onValueChange = { receiverWallet = it; errorText = null },
                label = { Text("Creator Royalty Receiver (0x...)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth().testTag("tool_erc2981_receiver_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tokenId,
                    onValueChange = { tokenId = it; errorText = null },
                    label = { Text("Token ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = salePriceUsd,
                    onValueChange = { salePriceUsd = it; errorText = null },
                    label = { Text("Sale Price USD") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.2f),
                )
                OutlinedTextField(
                    value = royaltyPercent,
                    onValueChange = { royaltyPercent = it; errorText = null },
                    label = { Text("Royalty %") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            errorText?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    if (!onEnsureWriteAccess()) return@Button
                    runCatching {
                        TokenizationAdvancedToolsEngine.buildErc2981RoyaltySpec(
                            tokenContract = tokenContract,
                            tokenIdRaw = tokenId,
                            receiverAddress = receiverWallet,
                            salePriceUsd = salePriceUsd.replace(",", "").toDoubleOrNull() ?: 0.0,
                            incomingRoyaltyPercent = royaltyPercent.toDoubleOrNull() ?: 10.0,
                            chainId = chainId,
                        )
                    }.fold(
                        onSuccess = {
                            result = it
                            errorText = null
                            onStatusMessage("Built ERC-2981 royaltyInfo spec (${it.royaltyBps} bps incoming, $0.00 creator payout).")
                        },
                        onFailure = {
                            result = null
                            errorText = it.message ?: "Unable to build ERC-2981 spec."
                        },
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = brand.emerald, contentColor = brand.onEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tool_erc2981_build_btn"),
            ) {
                Text("Build ERC-2981 Royalty Spec", fontWeight = FontWeight.Bold)
            }
            result?.let { r ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("tool_erc2981_output"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Selector: ${r.selectorHex} (${r.royaltyBps} bps)", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = brand.emerald)
                        Text("Incoming Royalty: ${usd.format(r.incomingRoyaltyUsd)} • Creator Paid Out: ${usd.format(r.creatorPaidOutUsd)}", style = MaterialTheme.typography.bodySmall)
                        Text("Calldata: ${r.calldataHex.take(42)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CopyChipButton("Calldata") { onCopy("ERC-2981 calldata", r.calldataHex) }
                            CopyChipButton("EIP-681") { onCopy("ERC-2981 EIP-681 URI", r.eip681Uri) }
                            CopyChipButton("JSON") { onCopy("ERC-2981 config JSON", r.configJson) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Erc6551TbaBuilderCard(
    chainId: Long,
    onCopy: (String, String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onEnsureWriteAccess: () -> Boolean,
) {
    val brand = LocalAnikaBrandColors.current
    var tokenContract by rememberSaveable { mutableStateOf(AnikaSeedData.IP_VAULT_ADDRESS) }
    var tokenId by rememberSaveable { mutableStateOf("1") }
    var saltLabel by rememberSaveable { mutableStateOf("ANIKA-IP-TBA-V1") }
    var result by remember { mutableStateOf<Erc6551TbaSpecResult?>(null) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_erc6551_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AccountTree, contentDescription = null, tint = brand.cyan)
                Column {
                    Text("ERC-6551 Token-Bound Account", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Canonical v0.3.1 registry smart account binding for IP NFTs", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                }
            }
            OutlinedTextField(
                value = tokenContract,
                onValueChange = { tokenContract = it; errorText = null },
                label = { Text("IP NFT Contract (0x...)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth().testTag("tool_erc6551_contract_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tokenId,
                    onValueChange = { tokenId = it; errorText = null },
                    label = { Text("Token ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = saltLabel,
                    onValueChange = { saltLabel = it; errorText = null },
                    label = { Text("Salt Label") },
                    singleLine = true,
                    modifier = Modifier.weight(1.8f),
                )
            }
            errorText?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    if (!onEnsureWriteAccess()) return@Button
                    runCatching {
                        TokenizationAdvancedToolsEngine.buildErc6551TbaSpec(
                            tokenContract = tokenContract,
                            tokenIdRaw = tokenId,
                            saltLabel = saltLabel,
                            chainId = chainId,
                        )
                    }.fold(
                        onSuccess = {
                            result = it
                            errorText = null
                            onStatusMessage("Built ERC-6551 createAccount calldata targeting Base v0.3.1 registry.")
                        },
                        onFailure = {
                            result = null
                            errorText = it.message ?: "Unable to build ERC-6551 spec."
                        },
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = brand.cyan, contentColor = brand.onCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tool_erc6551_build_btn"),
            ) {
                Text("Build ERC-6551 TBA Calldata", fontWeight = FontWeight.Bold)
            }
            result?.let { r ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("tool_erc6551_output"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Registry: ${r.registryAddress}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = brand.cyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Binding SHA-256: ${r.deterministicBindingHash}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(r.summaryNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CopyChipButton("Calldata") { onCopy("ERC-6551 createAccount calldata", r.createAccountCalldataHex) }
                            CopyChipButton("EIP-681") { onCopy("ERC-6551 EIP-681 URI", r.eip681Uri) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EasLegalWrapperBuilderCard(
    defaultOwnerWallet: String,
    chainId: Long,
    onCopy: (String, String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onEnsureWriteAccess: () -> Boolean,
) {
    val brand = LocalAnikaBrandColors.current
    var legalEntity by rememberSaveable { mutableStateOf("Anika Incorporated") }
    var docketRef by rememberSaveable { mutableStateOf("ANIKA-IP-2026-001") }
    var jurisdiction by rememberSaveable { mutableStateOf("US-WA") }
    var docRef by rememberSaveable { mutableStateOf("") }
    var tokenContract by rememberSaveable { mutableStateOf(AnikaSeedData.IP_VAULT_ADDRESS) }
    var tokenId by rememberSaveable { mutableStateOf("1") }
    var ownerWallet by rememberSaveable { mutableStateOf(defaultOwnerWallet) }
    var result by remember { mutableStateOf<EasLegalAttestationResult?>(null) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_eas_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = brand.amber)
                Column {
                    Text("EAS Base Legal-Wrapper Builder", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Links legal entity & docket hash to canonical Base EAS", style = MaterialTheme.typography.labelSmall, color = brand.amber)
                }
            }
            OutlinedTextField(
                value = legalEntity,
                onValueChange = { legalEntity = it; errorText = null },
                label = { Text("Legal Entity") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = docketRef,
                    onValueChange = { docketRef = it; errorText = null },
                    label = { Text("IP Docket Ref") },
                    singleLine = true,
                    modifier = Modifier.weight(1.7f).testTag("tool_eas_docket_input"),
                )
                OutlinedTextField(
                    value = jurisdiction,
                    onValueChange = { jurisdiction = it; errorText = null },
                    label = { Text("Jurisdiction") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = docRef,
                onValueChange = { docRef = it; errorText = null },
                label = { Text("Document URI / Filing Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tokenContract,
                    onValueChange = { tokenContract = it; errorText = null },
                    label = { Text("Token Contract (0x...)") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.weight(2.2f),
                )
                OutlinedTextField(
                    value = tokenId,
                    onValueChange = { tokenId = it; errorText = null },
                    label = { Text("ID") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                )
            }
            OutlinedTextField(
                value = ownerWallet,
                onValueChange = { ownerWallet = it; errorText = null },
                label = { Text("Creator Beneficiary Wallet (0x...)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth(),
            )
            errorText?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    if (!onEnsureWriteAccess()) return@Button
                    runCatching {
                        TokenizationAdvancedToolsEngine.buildEasLegalAttestation(
                            legalEntity = legalEntity,
                            ipDocketRef = docketRef,
                            tokenContract = tokenContract,
                            tokenIdRaw = tokenId,
                            ownerWallet = ownerWallet,
                            jurisdiction = jurisdiction,
                            documentReference = docRef,
                            chainId = chainId,
                        )
                    }.fold(
                        onSuccess = {
                            result = it
                            errorText = null
                            onStatusMessage("Generated EAS Base legal-wrapper attestation blueprint for ${it.ipDocketRef}.")
                        },
                        onFailure = {
                            result = null
                            errorText = it.message ?: "Unable to build EAS attestation."
                        },
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = brand.amber, contentColor = brand.onAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tool_eas_build_btn"),
            ) {
                Text("Generate EAS Attestation JSON", fontWeight = FontWeight.Bold)
            }
            result?.let { r ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("tool_eas_output"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("EAS: ${r.easContractAddress}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = brand.amber, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Document SHA-256: ${r.documentSha256}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Digest SHA-256: ${r.attestationDigestSha256}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Local blueprint only • 0% paid out by creator", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        CopyChipButton("Attestation JSON") { onCopy("EAS attestation JSON", r.attestationJson) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Erc1155BatchMintBuilderCard(
    defaultOwnerWallet: String,
    chainId: Long,
    onCopy: (String, String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onEnsureWriteAccess: () -> Boolean,
) {
    val brand = LocalAnikaBrandColors.current
    var contractAddress by rememberSaveable { mutableStateOf(AnikaSeedData.IP_VAULT_ADDRESS) }
    var recipientAddress by rememberSaveable { mutableStateOf(defaultOwnerWallet) }
    var tokenIdsCsv by rememberSaveable { mutableStateOf("1,2,3") }
    var amountsCsv by rememberSaveable { mutableStateOf("100,250,50") }
    var result by remember { mutableStateOf<Erc1155BatchMintResult?>(null) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_erc1155_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Layers, contentDescription = null, tint = brand.violet)
                Column {
                    Text("ERC-1155 Batch Mint Calldata", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Single-tx gas-efficient mintBatch(address,uint256[],uint256[],bytes)", style = MaterialTheme.typography.labelSmall, color = brand.violet)
                }
            }
            OutlinedTextField(
                value = contractAddress,
                onValueChange = { contractAddress = it; errorText = null },
                label = { Text("ERC-1155 Contract (0x...)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth().testTag("tool_erc1155_contract_input"),
            )
            OutlinedTextField(
                value = recipientAddress,
                onValueChange = { recipientAddress = it; errorText = null },
                label = { Text("Recipient Wallet (0x...)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth().testTag("tool_erc1155_recipient_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = tokenIdsCsv,
                    onValueChange = { tokenIdsCsv = it; errorText = null },
                    label = { Text("Token IDs (CSV)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = amountsCsv,
                    onValueChange = { amountsCsv = it; errorText = null },
                    label = { Text("Amounts (CSV)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            errorText?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    if (!onEnsureWriteAccess()) return@Button
                    runCatching {
                        TokenizationAdvancedToolsEngine.buildErc1155BatchMintCalldata(
                            contractAddress = contractAddress,
                            recipientAddress = recipientAddress,
                            tokenIdsCsv = tokenIdsCsv,
                            amountsCsv = amountsCsv,
                            chainId = chainId,
                        )
                    }.fold(
                        onSuccess = {
                            result = it
                            errorText = null
                            onStatusMessage("Built ERC-1155 mintBatch calldata (${it.tokenIds.size} IDs, ${it.totalUnits} total units).")
                        },
                        onFailure = {
                            result = null
                            errorText = it.message ?: "Unable to build ERC-1155 batch calldata."
                        },
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = brand.violet, contentColor = brand.onViolet),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tool_erc1155_build_btn"),
            ) {
                Text("Build ERC-1155 Batch Calldata", fontWeight = FontWeight.Bold)
            }
            result?.let { r ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("tool_erc1155_output"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Selector: ${r.selectorHex} • ${r.tokenIds.size} IDs • ${r.totalUnits} units", style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = brand.violet)
                        Text("Calldata: ${r.calldataHex.take(42)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CopyChipButton("Calldata") { onCopy("ERC-1155 mintBatch calldata", r.calldataHex) }
                            CopyChipButton("EIP-681") { onCopy("ERC-1155 EIP-681 URI", r.eip681Uri) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CopyChipButton(
    label: String,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy $label", modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label)
    }
}
