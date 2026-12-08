package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.MusicAssetEntity
import com.example.data.model.NftAuditOperationEntity
import com.example.data.model.NftBuilderConnectorEntity
import com.example.data.model.NftCollectionEntity
import com.example.data.model.NftDraftAssetEntity
import com.example.data.model.NftGitHubRepoPolicyEntity
import com.example.data.model.NftMarketplaceConnectorEntity
import com.example.nexus.NftAgentSuiteUiState
import com.example.nexus.NftImageGenStatus
import com.example.nexus.NftSuiteTab
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.LeonardGarciaRegistry
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NftAgentSuiteScreen(
    state: NftAgentSuiteUiState,
    linkedWalletAddress: String?,
    isCoinbaseWalletInstalled: Boolean,
    onSelectTab: (NftSuiteTab) -> Unit,
    onSelectCollection: (String) -> Unit,
    onSelectDraft: (String) -> Unit,
    onCreateCollection: (name: String, symbol: String, description: String, chainName: String, chainId: Long, royaltyBps: Int, standard: String) -> Unit,
    onCreateDraft: (collectionId: String, name: String, artPrompt: String, creatorAttribution: String, ownerAttribution: String) -> Unit,
    onCreateTypedDraft: (collectionId: String, name: String, mediaType: String, tokenStandard: String, supplyCount: String, artPrompt: String, creatorAttribution: String, ownerAttribution: String) -> Unit = { c, n, _, _, _, p, cr, ow -> onCreateDraft(c, n, p, cr, ow) },
    onGenerateArtwork: (draftId: String, promptOverride: String) -> Unit,
    onGenerateMetadata: (draftId: String, conceptOverride: String) -> Unit,
    onAttachMusicAudioMaster: (assetId: String, uri: android.net.Uri, format: String) -> Unit = { _, _, _ -> },
    onConvertMusicAssetToNft: (MusicAssetEntity, collectionId: String, standard: String, supplyCount: String) -> Unit = { _, _, _, _ -> },
    onStageMultiMarketplaceListings: (draftId: String, marketplaces: List<String>, priceEth: String, royaltyBps: Int) -> Unit = { _, _, _, _ -> },
    onRunAgentGitHubWorkflow: (assignedAgent: String, owner: String, repo: String, workflowType: String, objective: String, tokenOptional: String?) -> Unit = { _, _, _, _, _, _ -> },
    onToggleServiceDelegation: (String) -> Unit = {},
    onRefreshWalletInventory: (owner: String, contractOptional: String?, tokenId: String, standard: String) -> Unit = { _, _, _, _ -> },
    onPrepareTransferTransaction: (draftId: String, contractAddress: String, fromAddr: String, toAddr: String, tokenId: Long, standard: String, amount: Long, chainId: Long) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onVerifyBaseTransaction: (txHash: String, draftIdOptional: String?) -> Unit = { _, _ -> },
    onAddGitHubPolicy: (owner: String, repo: String, defaultBranch: String, installationId: String) -> Unit,
    onToggleGitHubAllowlist: (policyId: String) -> Unit,
    onDispatchGitHubPr: (draftId: String, owner: String, repo: String, installationTokenOptional: String?) -> Unit,
    onRunMarketplaceDiscovery: (providerKey: String, slugOrQuery: String, optionalApiKey: String?) -> Unit,
    onToggleBuilderConnector: (connectorId: String) -> Unit,
    onPrepareMintTransaction: (draftId: String, contractAddress: String, recipientAddress: String, mintPriceEth: String, chainId: Long) -> Unit,
    onSendMintViaCoinbaseWallet: (draftId: String) -> Unit,
    onConnectWallet: () -> Unit,
    onCopyText: (label: String, value: String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateCollectionDialog by remember { mutableStateOf(false) }
    var showCreateDraftDialog by remember { mutableStateOf(false) }
    var showAddRepoDialog by remember { mutableStateOf(false) }

    val selectedCollection = remember(state.collections, state.selectedCollectionId) {
        state.collections.firstOrNull { it.id == state.selectedCollectionId } ?: state.collections.firstOrNull()
    }
    val selectedDraft = remember(state.draftAssets, state.selectedDraftId) {
        state.draftAssets.firstOrNull { it.id == state.selectedDraftId } ?: state.draftAssets.firstOrNull()
    }

    LaunchedEffect(state.lastBannerMessage, state.lastErrorMessage) {
        val msg = state.lastErrorMessage ?: state.lastBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            onDismissMessages()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier
            .fillMaxSize()
            .testTag("nft_agent_suite_screen"),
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
                    .testTag("nft_suite_lazy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "hero_header") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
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
                                Text(
                                    text = "ANIKA AI NFT AGENT SUITE • COMMAND CENTER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                Badge(containerColor = brand.emeraldContainer) {
                                    Text(
                                        text = "6 MODULES • BASE 8453",
                                        color = brand.emerald,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = "ANIKA NFT & Digital Asset Command Center",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Delegated service accounts automate ERC-721/1155 artwork, Music NFTs, Video NFTs, GitHub code/CI workflows, and multi-marketplace staging; Coinbase Wallet signing remains strictly user-authorized.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                StatusPill(label = "Collections", value = state.collections.size.toString())
                                StatusPill(label = "Drafts", value = state.draftAssets.size.toString())
                                StatusPill(label = "Listings", value = state.marketplaceListings.size.toString())
                                StatusPill(label = "Connectors", value = state.builderConnectors.size.toString())
                                StatusPill(label = "Delegated", value = state.serviceDelegations.count { it.isDelegationActive }.toString())
                            }
                        }
                    }
                }

                item(key = "tab_strip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NftSuiteTab.entries.forEach { tab ->
                            FilterChip(
                                selected = state.activeTab == tab,
                                onClick = { onSelectTab(tab) },
                                label = { Text(tab.title) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("nft_tab_${tab.name.lowercase(Locale.US)}"),
                            )
                        }
                    }
                }

                when (state.activeTab) {
                    NftSuiteTab.STUDIO -> {
                        item(key = "studio_collections") {
                            CollectionsAndDraftPickerCard(
                                collections = state.collections,
                                selectedCollection = selectedCollection,
                                drafts = state.draftAssets,
                                selectedDraft = selectedDraft,
                                onSelectCollection = onSelectCollection,
                                onSelectDraft = onSelectDraft,
                                onNewCollection = { showCreateCollectionDialog = true },
                                onNewDraft = { showCreateDraftDialog = true },
                            )
                        }
                        if (selectedDraft != null) {
                            item(key = "studio_workbench_${selectedDraft.id}") {
                                AiNftStudioWorkbenchCard(
                                    draft = selectedDraft,
                                    imageGenStatus = state.imageGenStatus,
                                    isGeneratingMetadata = state.isGeneratingMetadata,
                                    onGenerateArtwork = { prompt ->
                                        onGenerateArtwork(selectedDraft.id, prompt)
                                    },
                                    onGenerateMetadata = { concept ->
                                        onGenerateMetadata(selectedDraft.id, concept)
                                    },
                                    onCopyMetadata = {
                                        onCopyText("ERC-721 Metadata JSON", selectedDraft.tokenMetadataJson)
                                    },
                                )
                            }
                        }
                    }

                    NftSuiteTab.MUSIC_DIVISION -> {
                        item(key = "music_nft_division") {
                            MusicNftDivisionCard(
                                musicAssets = state.musicRegistryAssets,
                                royalties = state.musicRoyalties,
                                targetCollectionId = selectedCollection?.id,
                                onAttachAudioMaster = onAttachMusicAudioMaster,
                                onConvertMusicToNft = onConvertMusicAssetToNft,
                            )
                        }
                    }

                    NftSuiteTab.MARKETPLACES -> {
                        if (selectedDraft != null) {
                            item(key = "multi_marketplace_listings") {
                                MultiMarketplaceListingCard(
                                    draft = selectedDraft,
                                    listings = state.marketplaceListings,
                                    onStageListings = onStageMultiMarketplaceListings,
                                )
                            }
                        }
                        item(key = "marketplace_discovery_controls") {
                            MarketplaceDiscoveryCard(
                                isRunning = state.isRunningMarketplaceDiscovery,
                                onDiscoverOpenSea = { slug, key ->
                                    onRunMarketplaceDiscovery("OPENSEA", slug, key)
                                },
                                onDiscoverMagicEden = {
                                    onRunMarketplaceDiscovery("MAGIC_EDEN", "base", null)
                                },
                                onProbeRarible = { slug ->
                                    onRunMarketplaceDiscovery("RARIBLE", slug, null)
                                },
                            )
                        }
                        items(state.marketplaceConnectors, key = { it.id }) { connector ->
                            MarketplaceConnectorCard(
                                connector = connector,
                                onOpenDocs = { onOpenUrl(connector.docsUrl) },
                            )
                        }
                    }

                    NftSuiteTab.GITHUB_AGENT -> {
                        item(key = "github_agent_security_notice") {
                            GitHubAgentNoticeCard(
                                onAddPolicy = { showAddRepoDialog = true },
                            )
                        }
                        item(key = "ai_github_workflow_agent") {
                            AiGitHubWorkflowAgentCard(
                                workflows = state.agentRepoWorkflows,
                                isRunning = state.isRunningGitHubJob,
                                onRunWorkflow = onRunAgentGitHubWorkflow,
                            )
                        }
                        items(state.gitHubRepoPolicies, key = { it.id }) { policy ->
                            GitHubRepoPolicyCard(
                                policy = policy,
                                onToggleAllowlist = { onToggleGitHubAllowlist(policy.id) },
                            )
                        }
                        if (selectedDraft != null) {
                            item(key = "github_pr_dispatch") {
                                GitHubPrDispatcherCard(
                                    draft = selectedDraft,
                                    policies = state.gitHubRepoPolicies,
                                    isRunning = state.isRunningGitHubJob,
                                    lastPreparedPayload = state.lastPreparedPrPayload,
                                    onDispatchPr = { owner, repo, token ->
                                        onDispatchGitHubPr(selectedDraft.id, owner, repo, token)
                                    },
                                    onCopyPayload = { payload ->
                                        onCopyText("Staged GitHub PR Payload", payload)
                                    },
                                )
                            }
                        }
                    }

                    NftSuiteTab.WALLET_MINT -> {
                        item(key = "coinbase_separation_banner") {
                            CoinbaseCustodySeparationCard(
                                linkedWalletAddress = linkedWalletAddress,
                                isCoinbaseWalletInstalled = isCoinbaseWalletInstalled,
                                onConnectWallet = onConnectWallet,
                            )
                        }
                        if (selectedDraft != null) {
                            item(key = "mint_tx_builder_${selectedDraft.id}") {
                                UnsignedMintTxBuilderCard(
                                    draft = selectedDraft,
                                    defaultRecipient = linkedWalletAddress ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                                    isCoinbaseWalletInstalled = isCoinbaseWalletInstalled,
                                    onPrepareTx = { contractAddr, recipientAddr, ethVal, chainId ->
                                        onPrepareMintTransaction(
                                            selectedDraft.id,
                                            contractAddr,
                                            recipientAddr,
                                            ethVal,
                                            chainId,
                                        )
                                    },
                                    onSendViaCoinbaseWallet = {
                                        onSendMintViaCoinbaseWallet(selectedDraft.id)
                                    },
                                    onCopyCalldata = { hex ->
                                        onCopyText("ERC-721 safeMint Calldata", hex)
                                    },
                                )
                            }
                            item(key = "wallet_inventory_verifier_${selectedDraft.id}") {
                                WalletInventoryAndTransferVerifierCard(
                                    draft = selectedDraft,
                                    linkedWalletAddress = linkedWalletAddress,
                                    telemetry = state.walletTelemetry,
                                    holdingCheck = state.verifiedTokenHolding,
                                    verifiedTx = state.verifiedTxResult,
                                    isVerifyingOnchain = state.isVerifyingOnchain,
                                    onRefreshInventory = onRefreshWalletInventory,
                                    onPrepareTransfer = onPrepareTransferTransaction,
                                    onVerifyTxHash = onVerifyBaseTransaction,
                                )
                            }
                        }
                    }

                    NftSuiteTab.OPERATIONS -> {
                        item(key = "service_delegation_governance") {
                            ServiceDelegationGovernanceCard(
                                delegations = state.serviceDelegations,
                                onToggleDelegation = onToggleServiceDelegation,
                            )
                        }
                        item(key = "builder_registry_header") {
                            Text(
                                text = "AI Builder Connector Network (${state.builderConnectors.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        items(state.builderConnectors, key = { it.id }) { conn ->
                            BuilderConnectorRegistryCard(
                                connector = conn,
                                onToggleEnabled = { onToggleBuilderConnector(conn.id) },
                            )
                        }
                        item(key = "audit_ops_header") {
                            Text(
                                text = "NFT Operations & Audit History (${state.auditOperations.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        items(state.auditOperations, key = { it.id }) { op ->
                            NftAuditOperationCard(op = op)
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (showCreateCollectionDialog) {
        CreateCollectionDialog(
            onDismiss = { showCreateCollectionDialog = false },
            onCreate = { name, symbol, desc, chainName, chainId, royaltyBps, standard ->
                showCreateCollectionDialog = false
                onCreateCollection(name, symbol, desc, chainName, chainId, royaltyBps, standard)
            },
        )
    }

    if (showCreateDraftDialog && selectedCollection != null) {
        CreateDraftDialog(
            collectionName = selectedCollection.name,
            onDismiss = { showCreateDraftDialog = false },
            onCreate = { name, mediaType, standard, supplyCount, prompt, creator, owner ->
                showCreateDraftDialog = false
                onCreateTypedDraft(selectedCollection.id, name, mediaType, standard, supplyCount, prompt, creator, owner)
            },
        )
    }

    if (showAddRepoDialog) {
        AddGitHubPolicyDialog(
            onDismiss = { showAddRepoDialog = false },
            onAdd = { owner, repo, branch, installId ->
                showAddRepoDialog = false
                onAddGitHubPolicy(owner, repo, branch, installId)
            },
        )
    }
}

@Composable
private fun StatusPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$label:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionsAndDraftPickerCard(
    collections: List<NftCollectionEntity>,
    selectedCollection: NftCollectionEntity?,
    drafts: List<NftDraftAssetEntity>,
    selectedDraft: NftDraftAssetEntity?,
    onSelectCollection: (String) -> Unit,
    onSelectDraft: (String) -> Unit,
    onNewCollection: () -> Unit,
    onNewDraft: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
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
                Text(
                    text = "Collections & Drafts",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onNewCollection,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("nft_new_collection_btn"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Collection")
                    }
                    FilledButtonSmall(
                        label = "Draft",
                        onClick = onNewDraft,
                        tag = "nft_new_draft_btn",
                    )
                }
            }

            if (collections.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    collections.forEach { col ->
                        FilterChip(
                            selected = col.id == selectedCollection?.id,
                            onClick = { onSelectCollection(col.id) },
                            label = { Text("${col.name} (${col.symbol} • ${col.status})") },
                        )
                    }
                }
            }

            if (selectedCollection != null) {
                Text(
                    text = "Chain: ${selectedCollection.chainName} (${selectedCollection.chainId}) • Standard: ${selectedCollection.standard} • Contract: ${selectedCollection.contractAddress ?: "Not Deployed (Draft Only)"}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.cyan,
                )
            }

            HorizontalDivider()

            if (drafts.isNotEmpty()) {
                Text(
                    text = "Active NFT Drafts",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    drafts.forEach { draft ->
                        FilterChip(
                            selected = draft.id == selectedDraft?.id,
                            onClick = { onSelectDraft(draft.id) },
                            label = { Text("${draft.name} [${draft.mintStatus}]") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilledButtonSmall(label: String, onClick: () -> Unit, tag: String) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(tag),
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiNftStudioWorkbenchCard(
    draft: NftDraftAssetEntity,
    imageGenStatus: NftImageGenStatus,
    isGeneratingMetadata: Boolean,
    onGenerateArtwork: (String) -> Unit,
    onGenerateMetadata: (String) -> Unit,
    onCopyMetadata: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var promptText by remember(draft.id) { mutableStateOf(draft.artPrompt) }
    val isGeneratingImage = imageGenStatus is NftImageGenStatus.Generating && imageGenStatus.draftId == draft.id
    val loadedBitmap = remember(draft.imageLocalPath) {
        val path = draft.imageLocalPath
        if (path.isNotBlank() && File(path).exists()) {
            BitmapFactory.decodeFile(path)?.asImageBitmap()
        } else {
            null
        }
    }

    val parsedAttributes = remember(draft.attributesJson) {
        runCatching {
            val arr = JSONArray(draft.attributesJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(obj.optString("trait_type") to obj.optString("value"))
                }
            }
        }.getOrDefault(emptyList())
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = draft.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Mint Status: ${draft.mintStatus} • Publish: ${draft.marketplacePublishStatus}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = brand.emerald,
                    )
                }
                Badge(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(draft.imageModelUsed, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }

            // Artwork frame (real Gemini Nano Banana 2.1 bitmap only, never mocked canvas)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        isGeneratingImage -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp),
                            ) {
                                CircularProgressIndicator(color = brand.cyan)
                                Text(
                                    text = "Rendering NFT Artwork via Gemini Nano Banana 2.1...",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Cloud image generation typically takes 20–60s.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        loadedBitmap != null -> {
                            Image(
                                bitmap = loadedBitmap,
                                contentDescription = "Generated NFT Artwork for ${draft.name}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag("nft_rendered_artwork_image"),
                            )
                        }

                        else -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(20.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(44.dp),
                                )
                                Text(
                                    text = "No Artwork Rendered Yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Tap Generate Artwork below to invoke Firebase AI Logic (`gemini-nano-banana-2.1`).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (imageGenStatus is NftImageGenStatus.Error && imageGenStatus.draftId == draft.id) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = imageGenStatus.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                label = { Text("NFT Artwork & Concept Prompt") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nft_art_prompt_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onGenerateArtwork(promptText) },
                    enabled = !isGeneratingImage,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("nft_generate_art_btn"),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isGeneratingImage) "Rendering..." else "Generate Art")
                }
                OutlinedButton(
                    onClick = { onGenerateMetadata(promptText) },
                    enabled = !isGeneratingMetadata,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("nft_generate_metadata_btn"),
                ) {
                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isGeneratingMetadata) "Generating..." else "Gen Metadata")
                }
            }

            HorizontalDivider()

            Text(
                text = "Creator & Ownership Provenance",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Creator: ${draft.creatorAttribution}\nOwner: ${draft.ownerAttribution}\nSHA-256: ${draft.provenanceSha256}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (parsedAttributes.isNotEmpty()) {
                Text(
                    text = "ERC-721 Traits (${parsedAttributes.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    parsedAttributes.forEach { (k, v) ->
                        StatusPill(label = k, value = v)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nft_metadata_json_card"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "ERC-721 / OpenSea Metadata JSON",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(
                            onClick = onCopyMetadata,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Metadata JSON", modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy")
                        }
                    }
                    Text(
                        text = draft.tokenMetadataJson,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MarketplaceDiscoveryCard(
    isRunning: Boolean,
    onDiscoverOpenSea: (slug: String, apiKey: String?) -> Unit,
    onDiscoverMagicEden: () -> Unit,
    onProbeRarible: (slug: String) -> Unit,
) {
    var slug by remember { mutableStateOf("anika-inc") }
    var openSeaKey by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Live Marketplace Discovery & Drop Prep",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
                value = slug,
                onValueChange = { slug = it },
                label = { Text("Collection Slug / Address Query") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = openSeaKey,
                onValueChange = { openSeaKey = it },
                label = { Text("Optional OpenSea API v2 Key (x-api-key)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onDiscoverOpenSea(slug, openSeaKey.takeIf { it.isNotBlank() }) },
                    enabled = !isRunning,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("nft_discover_opensea_btn"),
                ) {
                    Text("OpenSea v2")
                }
                OutlinedButton(
                    onClick = onDiscoverMagicEden,
                    enabled = !isRunning,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("nft_discover_magiceden_btn"),
                ) {
                    Text("Magic Eden")
                }
                OutlinedButton(
                    onClick = { onProbeRarible(slug) },
                    enabled = !isRunning,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("nft_probe_rarible_btn"),
                ) {
                    Text("Rarible")
                }
            }
        }
    }
}

@Composable
private fun MarketplaceConnectorCard(
    connector: NftMarketplaceConnectorEntity,
    onOpenDocs: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = brand.cyan)
                    Text(
                        text = connector.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Badge(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(connector.adapterStatus, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
            Text(
                text = "Chains: ${connector.supportedChainsCsv} • Capabilities: ${connector.capabilitiesCsv}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = connector.lastDiscoverySummary,
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(
                onClick = onOpenDocs,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("API Docs (${connector.docsUrl})")
            }
        }
    }
}

@Composable
private fun GitHubAgentNoticeCard(
    onAddPolicy: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = brand.emerald)
                    Text(
                        text = "GitHub App Installation Agent",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(
                    onClick = onAddPolicy,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Allowlist Repo")
                }
            }
            Text(
                text = "Operators never paste long-lived personal access tokens (PATs). The publishing agent checks the repository allowlist below, creates a branch + commits ERC-721 metadata JSON + opens a PR via GitHub App installation auth, and audits every action.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GitHubRepoPolicyCard(
    policy: NftGitHubRepoPolicyEntity,
    onToggleAllowlist: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${policy.owner}/${policy.repo}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Branch: ${policy.defaultBranch} • Auth: ${policy.authMode} • Install: ${policy.installationId}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = policy.isAllowlisted,
                onCheckedChange = { onToggleAllowlist() },
                modifier = Modifier.testTag("nft_gh_toggle_${policy.id}"),
            )
        }
    }
}

@Composable
private fun GitHubPrDispatcherCard(
    draft: NftDraftAssetEntity,
    policies: List<NftGitHubRepoPolicyEntity>,
    isRunning: Boolean,
    lastPreparedPayload: String?,
    onDispatchPr: (owner: String, repo: String, installationTokenOptional: String?) -> Unit,
    onCopyPayload: (String) -> Unit,
) {
    val firstAllowlisted = policies.firstOrNull { it.isAllowlisted } ?: policies.firstOrNull()
    var owner by remember(firstAllowlisted) { mutableStateOf(firstAllowlisted?.owner ?: "leonardggarcia47-cell") }
    var repo by remember(firstAllowlisted) { mutableStateOf(firstAllowlisted?.repo ?: "Anika-inc") }
    var installationToken by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Dispatch Branch, Commit & Pull Request Job (${draft.name})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = owner,
                    onValueChange = { owner = it },
                    label = { Text("GitHub Owner") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = repo,
                    onValueChange = { repo = it },
                    label = { Text("Repository") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = installationToken,
                onValueChange = { installationToken = it },
                label = { Text("Short-Lived GitHub App Installation Token (Optional)") },
                placeholder = { Text("Leave blank to stage honest local PR manifest") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onDispatchPr(owner, repo, installationToken.takeIf { it.isNotBlank() }) },
                enabled = !isRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("nft_dispatch_gh_pr_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isRunning) "Dispatching PR Job..." else "Execute Allowlisted GitHub App PR Job")
            }

            if (!lastPreparedPayload.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Staged Branch & PR Manifest",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            TextButton(onClick = { onCopyPayload(lastPreparedPayload) }) {
                                Text("Copy")
                            }
                        }
                        Text(
                            text = lastPreparedPayload,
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
private fun CoinbaseCustodySeparationCard(
    linkedWalletAddress: String?,
    isCoinbaseWalletInstalled: Boolean,
    onConnectWallet: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = brand.cyan)
                    Text(
                        text = "Exchange vs Self-Custody Separation",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Badge(containerColor = if (isCoinbaseWalletInstalled) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(
                        text = if (isCoinbaseWalletInstalled) "org.toshi INSTALLED" else "WALLET NOT INSTALLED",
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
            Text(
                text = "Coinbase Exchange API access (spot prices / CEX trading) is strictly separated from Self-Custody NFT Signing. ANIKA prepares unsigned ERC-721 transactions on Base (Chain ID 8453) and delegates signing exclusively to Coinbase Wallet (`org.toshi`) — private keys are NEVER received or stored here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Active Self-Custody Address: ${linkedWalletAddress ?: "${LeonardGarciaRegistry.VALIDATOR_ADDRESS} (Not SDK-Linked Yet)"}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = brand.emerald,
            )
            OutlinedButton(
                onClick = onConnectWallet,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (linkedWalletAddress.isNullOrBlank()) "Connect Coinbase Wallet (org.toshi)" else "Reconnect Coinbase Wallet")
            }
        }
    }
}

@Composable
private fun UnsignedMintTxBuilderCard(
    draft: NftDraftAssetEntity,
    defaultRecipient: String,
    isCoinbaseWalletInstalled: Boolean,
    onPrepareTx: (contractAddress: String, recipientAddress: String, mintPriceEth: String, chainId: Long) -> Unit,
    onSendViaCoinbaseWallet: () -> Unit,
    onCopyCalldata: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var contractAddr by remember(draft.id) {
        mutableStateOf(draft.preparedTxTo ?: "0x0000000000000000000000000000000000008453")
    }
    var recipientAddr by remember(draft.id, defaultRecipient) { mutableStateOf(defaultRecipient) }
    var mintEth by remember { mutableStateOf("0.001") }
    var chainIdInput by remember { mutableStateOf(draft.preparedChainId.toString()) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Prepare Unsigned ERC-721 safeMint Transaction (${draft.name})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
                value = contractAddr,
                onValueChange = { contractAddr = it },
                label = { Text("Deployed ERC-721 Contract Address (Base 8453)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = recipientAddr,
                onValueChange = { recipientAddr = it },
                label = { Text("Recipient Self-Custody Address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = mintEth,
                    onValueChange = { mintEth = it },
                    label = { Text("Mint Value (ETH)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = chainIdInput,
                    onValueChange = { chainIdInput = it },
                    label = { Text("Chain ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Button(
                onClick = {
                    val cid = chainIdInput.trim().toLongOrNull() ?: LeonardGarciaRegistry.BASE_CHAIN_ID
                    onPrepareTx(contractAddr, recipientAddr, mintEth, cid)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("nft_prepare_mint_tx_btn"),
            ) {
                Text("Build Unsigned Mint Calldata")
            }

            if (!draft.preparedTxDataHex.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nft_prepared_tx_preview"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Status: ${draft.mintStatus} • Signed Hash: ${draft.signedTxHash ?: "Awaiting Coinbase Wallet Signature"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = brand.emerald,
                        )
                        Text(
                            text = "to: ${draft.preparedTxTo}\nvalue: ${draft.preparedTxValueWeiHex}\nchainId: ${draft.preparedChainId}\ndata: ${draft.preparedTxDataHex}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onCopyCalldata(draft.preparedTxDataHex) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Copy Calldata")
                            }
                            Button(
                                onClick = onSendViaCoinbaseWallet,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("nft_send_coinbase_wallet_btn"),
                            ) {
                                Text(
                                    if (isCoinbaseWalletInstalled) "Sign & Mint in Coinbase Wallet" else "Request Wallet Sign (Checks App)",
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuilderConnectorRegistryCard(
    connector: NftBuilderConnectorEntity,
    onToggleEnabled: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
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
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Extension, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(16.dp))
                    Text(
                        text = connector.connectorName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "${connector.category} • ${connector.status} • ${connector.authModel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = connector.endpointOrPackage,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
            Switch(
                checked = connector.isEnabled,
                onCheckedChange = { onToggleEnabled() },
            )
        }
    }
}

@Composable
private fun NftAuditOperationCard(op: NftAuditOperationEntity) {
    val brand = LocalAnikaBrandColors.current
    val fmt = remember { SimpleDateFormat("MMM d HH:mm:ss", Locale.US) }
    val timeLabel = remember(op.timestampEpochMs) { fmt.format(Date(op.timestampEpochMs)) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(16.dp))
                    Text(
                        text = op.operationType,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Badge(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(op.status, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
            Text(
                text = "${op.actorAgent} • ${op.networkOrPlatform} • $timeLabel",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = op.detailSummary,
                style = MaterialTheme.typography.bodySmall,
            )
            if (op.txOrPrReference.isNotBlank()) {
                Text(
                    text = "Ref: ${op.txOrPrReference}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.cyan,
                )
            }
        }
    }
}

@Composable
private fun CreateCollectionDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, symbol: String, description: String, chainName: String, chainId: Long, royaltyBps: Int, standard: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var symbol by remember { mutableStateOf("ANIKA") }
    var description by remember { mutableStateOf("") }
    var standard by remember { mutableStateOf("ERC-721") }
    var royaltyBps by remember { mutableStateOf("500") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("New NFT Collection (Base 8453)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Collection Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = symbol, onValueChange = { symbol = it }, label = { Text("Symbol") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Collection Lore / Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = royaltyBps, onValueChange = { royaltyBps = it }, label = { Text("Royalty BPS (500 = 5%)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = standard == "ERC-721", onClick = { standard = "ERC-721" }, label = { Text("ERC-721") })
                    FilterChip(selected = standard == "ERC-1155", onClick = { standard = "ERC-1155" }, label = { Text("ERC-1155") })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        onCreate(
                            name,
                            symbol,
                            description,
                            "Base",
                            LeonardGarciaRegistry.BASE_CHAIN_ID,
                            royaltyBps.trim().toIntOrNull() ?: 500,
                            standard,
                        )
                    }) {
                        Text("Create Draft Collection")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateDraftDialog(
    collectionName: String,
    onDismiss: () -> Unit,
    onCreate: (name: String, mediaType: String, standard: String, supplyCount: String, artPrompt: String, creatorAttribution: String, ownerAttribution: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("ARTWORK") }
    var standard by remember { mutableStateOf("ERC-721") }
    var supplyCount by remember { mutableStateOf("100") }
    var prompt by remember { mutableStateOf("") }
    var creator by remember { mutableStateOf("ANIKA INCORPORATED / Meta Muse") }
    var owner by remember { mutableStateOf("Leonard Garcia (${LeonardGarciaRegistry.VALIDATOR_ENS})") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("New Digital Asset Draft ($collectionName)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = mediaType == "ARTWORK", onClick = { mediaType = "ARTWORK" }, label = { Text("Artwork") })
                    FilterChip(selected = mediaType == "MUSIC_NFT", onClick = { mediaType = "MUSIC_NFT" }, label = { Text("Music NFT") })
                    FilterChip(selected = mediaType == "VIDEO_NFT", onClick = { mediaType = "VIDEO_NFT" }, label = { Text("Video NFT") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = standard == "ERC-721", onClick = { standard = "ERC-721" }, label = { Text("ERC-721") })
                    FilterChip(selected = standard == "ERC-1155", onClick = { standard = "ERC-1155" }, label = { Text("ERC-1155") })
                }
                if (standard == "ERC-1155") {
                    OutlinedTextField(value = supplyCount, onValueChange = { supplyCount = it }, label = { Text("ERC-1155 Edition Supply") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("NFT Item Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Artwork / Storyboard Prompt") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = creator, onValueChange = { creator = it }, label = { Text("Creator Attribution") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("Owner Attribution") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { onCreate(name, mediaType, standard, if (standard == "ERC-1155") supplyCount else "1", prompt, creator, owner) }) {
                        Text("Save Draft")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddGitHubPolicyDialog(
    onDismiss: () -> Unit,
    onAdd: (owner: String, repo: String, branch: String, installId: String) -> Unit,
) {
    var owner by remember { mutableStateOf("") }
    var repo by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf("main") }
    var installId by remember { mutableStateOf("app-install-pending") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Allowlist GitHub App Repository", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("Owner / Org") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = repo, onValueChange = { repo = it }, label = { Text("Repository Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Default Branch") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = installId, onValueChange = { installId = it }, label = { Text("GitHub App Installation ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { onAdd(owner, repo, branch, installId) }) {
                        Text("Save Policy")
                    }
                }
            }
        }
    }
}
