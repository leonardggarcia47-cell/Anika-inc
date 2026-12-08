package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.data.model.MusicAssetEntity
import com.example.data.model.MusicRoyaltyRecordEntity
import com.example.data.model.NftAgentRepoWorkflowEntity
import com.example.data.model.NftDraftAssetEntity
import com.example.data.model.NftMarketplaceListingEntity
import com.example.data.model.NftServiceAccountDelegationEntity
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.TokenCollateralCheckResult

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicNftDivisionCard(
    musicAssets: List<MusicAssetEntity>,
    royalties: List<MusicRoyaltyRecordEntity>,
    targetCollectionId: String?,
    onAttachAudioMaster: (assetId: String, uri: Uri, format: String) -> Unit,
    onConvertMusicToNft: (MusicAssetEntity, collectionId: String, standard: String, supplyCount: String) -> Unit,
    onGenerateCoverArtForDraft: (() -> Unit)? = null,
) {
    val brand = LocalAnikaBrandColors.current
    var pendingAttachAssetId by remember { mutableStateOf<String?>(null) }
    var chosenStandard by remember { mutableStateOf("ERC-721") }
    var supplyInput by remember { mutableStateOf("100") }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val id = pendingAttachAssetId
        if (uri != null && id != null) {
            val uriStr = uri.toString().lowercase()
            val fmt = if (uriStr.contains("mp3")) "MP3" else "WAV"
            onAttachAudioMaster(id, uri, fmt)
        }
        pendingAttachAssetId = null
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_nft_division_panel"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = brand.cyan)
                Text(
                    text = "Music NFT Division (Integrated Registry)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = "Ingest WAV/MP3 masters via Android Document Picker, inspect Music Asset Registry provenance + royalty logs, and convert masters into ERC-721 or ERC-1155 Music NFTs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = chosenStandard == "ERC-721",
                    onClick = { chosenStandard = "ERC-721" },
                    label = { Text("Master 1/1 (ERC-721)") },
                )
                FilterChip(
                    selected = chosenStandard == "ERC-1155",
                    onClick = { chosenStandard = "ERC-1155" },
                    label = { Text("Editions (ERC-1155)") },
                )
            }
            if (chosenStandard == "ERC-1155") {
                OutlinedTextField(
                    value = supplyInput,
                    onValueChange = { supplyInput = it },
                    label = { Text("ERC-1155 Edition Supply") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            HorizontalDivider()

            if (musicAssets.isEmpty()) {
                Text(
                    text = "Music Asset Registry catalog is syncing...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                musicAssets.forEach { track ->
                    val trackRoyaltiesUsd = royalties.filter { it.assetId == track.id }.sumOf { it.amountUsd }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = track.trackTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${track.artistCredits} • ${track.bpm} BPM • ${track.musicalKey} • ${track.frequencyReferences}",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.emerald,
                            )
                            Text(
                                text = "Master: ${track.audioFormat} • Logged Royalties: $${String.format("%.2f", trackRoyaltiesUsd)} • Owner: ${track.catalogOwner}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        pendingAttachAssetId = track.id
                                        audioPicker.launch(arrayOf("audio/wav", "audio/x-wav", "audio/mpeg", "audio/*"))
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Attach WAV/MP3")
                                }
                                Button(
                                    onClick = {
                                        val colId = targetCollectionId ?: "col-anika-nexus-base"
                                        val supply = if (chosenStandard == "ERC-1155") supplyInput else "1"
                                        onConvertMusicToNft(track, colId, chosenStandard, supply)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("convert_music_nft_${track.id}"),
                                ) {
                                    Text("Convert to $chosenStandard NFT")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiMarketplaceListingCard(
    draft: NftDraftAssetEntity,
    listings: List<NftMarketplaceListingEntity>,
    onStageListings: (draftId: String, marketplaces: List<String>, priceEth: String, royaltyBps: Int) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var priceEth by remember { mutableStateOf("0.05") }
    var useOpenSea by remember { mutableStateOf(true) }
    var useMagicEden by remember { mutableStateOf(true) }
    var useRarible by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("multi_marketplace_listing_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Sell, contentDescription = null, tint = brand.emerald)
                Text(
                    text = "Multi-Marketplace Listing Manager (${draft.name})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = useOpenSea, onClick = { useOpenSea = !useOpenSea }, label = { Text("OpenSea") })
                FilterChip(selected = useMagicEden, onClick = { useMagicEden = !useMagicEden }, label = { Text("Magic Eden") })
                FilterChip(selected = useRarible, onClick = { useRarible = !useRarible }, label = { Text("Rarible (Adapter)") })
            }
            OutlinedTextField(
                value = priceEth,
                onValueChange = { priceEth = it },
                label = { Text("Target Listing Price (ETH on Base 8453)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val selected = buildList {
                        if (useOpenSea) add("OPENSEA")
                        if (useMagicEden) add("MAGIC_EDEN")
                        if (useRarible) add("RARIBLE")
                    }.ifEmpty { listOf("OPENSEA") }
                    onStageListings(draft.id, selected, priceEth, 500)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("stage_multi_listings_btn"),
            ) {
                Text("Stage Multi-Marketplace Listings")
            }

            if (listings.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Managed Listings (${listings.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                listings.forEach { lst ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("${lst.marketplaceKey} • ${lst.assetName}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Badge { Text(lst.listingStatus, modifier = Modifier.padding(horizontal = 4.dp)) }
                            }
                            Text(
                                text = "${lst.listPriceEth} ${lst.currencySymbol} • ${lst.tokenStandard} • Royalty ${lst.royaltyBps / 100.0}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            Text(text = lst.externalOrderOrUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiGitHubWorkflowAgentCard(
    workflows: List<NftAgentRepoWorkflowEntity>,
    isRunning: Boolean,
    onRunWorkflow: (assignedAgent: String, owner: String, repo: String, workflowType: String, objective: String, tokenOptional: String?) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var agentName by remember { mutableStateOf("Meta Muse GitHub Agent") }
    var owner by remember { mutableStateOf("leonardggarcia47-cell") }
    var repo by remember { mutableStateOf("Anika-inc") }
    var workflowType by remember { mutableStateOf("INTEGRATION_CODE_GEN") }
    var objective by remember { mutableStateOf("Generate Base 8453 ERC-721 / ERC-1155 OpenSea metadata & CI deployment workflow") }
    var installToken by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_github_workflow_agent_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Code, contentDescription = null, tint = brand.cyan)
                Text(
                    text = "Autonomous GitHub Engineering & CI Agent",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedTextField(value = agentName, onValueChange = { agentName = it }, label = { Text("Assigned AI Agent") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("Owner") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = repo, onValueChange = { repo = it }, label = { Text("Repository") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = workflowType == "INTEGRATION_CODE_GEN",
                    onClick = { workflowType = "INTEGRATION_CODE_GEN" },
                    label = { Text("Write Code") },
                )
                FilterChip(
                    selected = workflowType == "CI_TEST_DEPLOY_WORKFLOW",
                    onClick = { workflowType = "CI_TEST_DEPLOY_WORKFLOW" },
                    label = { Text("CI Test & Deploy") },
                )
                FilterChip(
                    selected = workflowType == "REPO_BOOTSTRAP",
                    onClick = { workflowType = "REPO_BOOTSTRAP" },
                    label = { Text("Create Repo") },
                )
            }
            OutlinedTextField(
                value = objective,
                onValueChange = { objective = it },
                label = { Text("Assigned Engineering Objective") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = installToken,
                onValueChange = { installToken = it },
                label = { Text("Optional GitHub App Token (Service Account)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    onRunWorkflow(agentName, owner, repo, workflowType, objective, installToken.takeIf { it.isNotBlank() })
                },
                enabled = !isRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("run_ai_github_workflow_btn"),
            ) {
                Text(if (isRunning) "Executing Delegated Workflow..." else "Run Delegated Agent Workflow")
            }

            if (workflows.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Assigned Agent Projects & Generated Artifacts (${workflows.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                workflows.take(4).forEach { wf ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${wf.assignedAgent} → ${wf.generatedFilePath}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Badge { Text(wf.executionStatus, modifier = Modifier.padding(horizontal = 4.dp)) }
                            }
                            Text(
                                text = "Repo: ${wf.targetRepoFullName} • Type: ${wf.workflowType} • Model: ${wf.modelUsed}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = wf.generatedCodeOrPlan.take(320),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WalletInventoryAndTransferVerifierCard(
    draft: NftDraftAssetEntity,
    linkedWalletAddress: String?,
    telemetry: BaseAddressRpcTelemetry?,
    holdingCheck: TokenCollateralCheckResult?,
    verifiedTx: BaseTxVerificationResult?,
    isVerifyingOnchain: Boolean,
    onRefreshInventory: (owner: String, contractOptional: String?, tokenId: String, standard: String) -> Unit,
    onPrepareTransfer: (draftId: String, contractAddress: String, fromAddr: String, toAddr: String, tokenId: Long, standard: String, amount: Long, chainId: Long) -> Unit,
    onVerifyTxHash: (txHash: String, draftIdOptional: String?) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val activeOwner = linkedWalletAddress?.takeIf { it.isNotBlank() } ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
    var contractInput by remember(draft.id) { mutableStateOf(draft.preparedTxTo ?: "") }
    var transferToInput by remember { mutableStateOf("") }
    var tokenIdInput by remember { mutableStateOf("1") }
    var txHashInput by remember(draft.signedTxHash) { mutableStateOf(draft.signedTxHash ?: "") }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_inventory_verifier_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = brand.cyan)
                Text("Wallet Inventory, NFT Transfers & Base Tx Verifier", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            OutlinedTextField(
                value = contractInput,
                onValueChange = { contractInput = it },
                label = { Text("NFT Contract Address (0x... on Base 8453)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = {
                    onRefreshInventory(
                        activeOwner,
                        contractInput.takeIf { it.isNotBlank() },
                        tokenIdInput.ifBlank { "1" },
                        draft.tokenStandard.replace("-", ""),
                    )
                },
                enabled = !isVerifyingOnchain,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_wallet_inventory_btn"),
            ) {
                Text(if (isVerifyingOnchain) "Querying Base Mainnet RPC..." else "Sync Base Wallet Inventory & Holdings")
            }

            if (telemetry != null) {
                Text(
                    text = "Base Balance: ${telemetry.ethBalanceFormatted} • Tx Nonce: ${telemetry.txCount} • Endpoint: ${telemetry.rpcEndpoint}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.emerald,
                )
            }
            if (holdingCheck != null) {
                Text(
                    text = "Contract Balance (${holdingCheck.standard} #${holdingCheck.tokenId}): ${holdingCheck.balanceRaw} • Holder Verified: ${holdingCheck.isVerifiedHolder}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.cyan,
                )
            }

            HorizontalDivider()

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(18.dp))
                Text("Prepare Unsigned NFT Transfer (safeTransferFrom)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = transferToInput, onValueChange = { transferToInput = it }, label = { Text("Transfer To (0x...)") }, singleLine = true, modifier = Modifier.weight(2f))
                OutlinedTextField(value = tokenIdInput, onValueChange = { tokenIdInput = it }, label = { Text("Token ID") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    onPrepareTransfer(
                        draft.id,
                        contractInput,
                        activeOwner,
                        transferToInput,
                        tokenIdInput.trim().toLongOrNull() ?: 1L,
                        draft.tokenStandard,
                        1L,
                        LeonardGarciaRegistry.BASE_CHAIN_ID,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("prepare_nft_transfer_btn"),
            ) {
                Text("Build Unsigned Transfer Calldata (Protected Sign)")
            }

            HorizontalDivider()

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(18.dp))
                Text("On-Chain Base Transaction Verification", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = txHashInput,
                onValueChange = { txHashInput = it },
                label = { Text("Transaction Hash (0x64-hex)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = { onVerifyTxHash(txHashInput, draft.id) },
                enabled = !isVerifyingOnchain,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("verify_base_tx_btn"),
            ) {
                Text("Verify On-Chain Transaction Status")
            }
            if (verifiedTx != null) {
                Text(
                    text = "Tx ${verifiedTx.txHash.take(14)}… -> ${verifiedTx.statusLabel} • Block: ${verifiedTx.blockNumber ?: "pending"} • Gas: ${verifiedTx.gasUsed ?: "--"}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.emerald,
                )
            }
        }
    }
}

@Composable
fun ServiceDelegationGovernanceCard(
    delegations: List<NftServiceAccountDelegationEntity>,
    onToggleDelegation: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_delegations_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = brand.emerald)
                Text("Delegated Service Accounts & Authorization Boundaries", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Text(
                text = "Agents execute non-custody workflows autonomously via scoped service accounts while wallet signing, transfers, and deployments enforce explicit Coinbase Wallet authorization.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            delegations.forEach { del ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(del.agentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Badge(
                                    containerColor = if (del.requiresOperatorAuthorization) MaterialTheme.colorScheme.errorContainer else brand.emeraldContainer,
                                ) {
                                    Text(
                                        text = if (del.requiresOperatorAuthorization) "USER AUTH REQUIRED" else "DELEGATED",
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                                }
                            }
                            Text(del.serviceAccountId, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.cyan)
                            Text("Scopes: ${del.scopeCsv}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = del.isDelegationActive,
                            onCheckedChange = { onToggleDelegation(del.id) },
                            modifier = Modifier.testTag("toggle_delegation_${del.id}"),
                        )
                    }
                }
            }
        }
    }
}
