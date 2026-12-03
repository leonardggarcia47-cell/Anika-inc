package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.AgentTradeProposal
import com.example.data.model.AnikaSeedData
import com.example.data.model.ArchitectureModule
import com.example.data.model.BaseContractSpec
import com.example.data.model.BaseScanAddressOverview
import com.example.data.model.BaseScanTxEntry
import com.example.data.model.EthPriceAlert
import com.example.data.model.LedgerAuditEntry
import com.example.data.model.NexusEngineModule
import com.example.data.model.OwnershipAttestation
import com.example.data.model.RecipeDeedEntry
import com.example.data.model.VerifiableAssetOption
import com.example.data.model.VerifiedAssetRecord
import com.example.data.model.WorldProject
import com.example.data.model.AnimatedVisualWorld
import com.example.data.model.VisualWorldFilter
import com.example.data.model.VisualWorldGridLayoutMode
import com.example.data.model.VisualWorldsUiState
import com.example.ui.components.AnimatedVisualWorldsGridSection
import com.example.lending.BaseIpArchitectureBuilder
import com.example.lending.BaseIpAssetNode
import com.example.lending.BaseIpHierarchySnapshot
import com.example.ui.AgentWalletUiState
import com.example.ui.EthPriceTrackerUiState
import com.example.ui.WalletVerificationUiState
import com.example.ui.components.AgentWalletTradeCard
import com.example.ui.components.BaseIpHierarchyCard
import com.example.ui.components.CollateralLendingPanel
import com.example.ui.components.IpCollateralUiState
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.CoinbaseWalletManager
import com.example.wallet.HttpBaseRpcClient
import java.text.NumberFormat
import java.util.Locale

@Composable
fun WorldsAndIpScreen(
    ledgerEntries: List<LedgerAuditEntry>,
    verifiedAssets: List<VerifiedAssetRecord>,
    recipeDeeds: List<RecipeDeedEntry>,
    ownershipAttestations: List<OwnershipAttestation>,
    walletState: WalletVerificationUiState,
    baseScanOverview: BaseScanAddressOverview,
    baseScanSyncing: Boolean,
    baseScanSyncError: String?,
    selectedBaseTxFilter: String,
    ethPriceState: EthPriceTrackerUiState,
    ethPriceAlerts: List<EthPriceAlert>,
    agentWalletState: AgentWalletUiState,
    agentTradeProposals: List<AgentTradeProposal>,
    selectedAuditRail: String?,
    selectedAuditCategory: String?,
    selectedRecipeCategory: String,
    onRefreshBaseRpc: () -> Unit,
    onSelectBaseTxFilter: (String) -> Unit,
    onFetchEthPrice: () -> Unit,
    onToggleAutoTrackPrice: (Boolean) -> Unit,
    onUpdateCustomRpcUrl: (String) -> Unit,
    onAddEthPriceAlert: (String, String) -> Unit,
    onToggleEthPriceAlert: (String, Boolean) -> Unit,
    onDeleteEthPriceAlert: (String) -> Unit,
    onDismissEthAlertBanner: () -> Unit,
    onToggleAgentLiveMode: (Boolean) -> Unit,
    onRunTradeAgent: (String) -> Unit,
    onApproveTradeProposal: (String) -> Unit,
    onRejectTradeProposal: (String) -> Unit,
    onDeleteTradeProposal: (String) -> Unit,
    onDismissAgentError: () -> Unit,
    onSelectAgentVolumeTier: ((com.example.wallet.AgentVolumeTier) -> Unit)? = null,
    onSyncCoinbaseWalletPayout: (() -> Unit)? = null,
    onSelectAuditRail: (String?) -> Unit,
    onSelectAuditCategory: (String?) -> Unit,
    onSelectRecipeCategory: (String) -> Unit,
    onImportLedgerCsv: (Uri) -> Unit,
    onToggleAssetVisibility: (VerifiedAssetRecord) -> Unit,
    onSaveAssetRecord: (VerifiedAssetRecord) -> Unit,
    onConnectCoinbaseWallet: () -> Unit,
    onDisconnectCoinbaseWallet: () -> Unit,
    onSelectVerifiableAsset: (VerifiableAssetOption) -> Unit,
    onSignOwnershipWithWallet: () -> Unit,
    onOpenManualVerifyDialog: () -> Unit,
    onDismissManualVerifyDialog: () -> Unit,
    onVerifyManualSignature: (String, String, String) -> Unit,
    onDeleteAttestation: (String) -> Unit,
    onOpenBaseQr: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopyIdentifier: (String, String) -> Unit,
    baseIpHierarchy: BaseIpHierarchySnapshot = BaseIpArchitectureBuilder.buildSnapshot(verifiedAssets, recipeDeeds),
    ipCollateralState: IpCollateralUiState = IpCollateralUiState(),
    onSelectCollateralAsset: (BaseIpAssetNode) -> Unit = {},
    onVerifyTokenCollateral: (String, String, String) -> Unit = { _, _, _ -> },
    onComputeIpValuation: (Double, Double) -> Unit = { _, _ -> },
    onVerifyAndLockValuation: () -> Unit = {},
    onValidateLocalDrawdown: (Double, String) -> Unit = { _, _ -> },
    onExecuteRemoteAuth: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onExecuteRemoteWithdraw: (String, Double, Double, Double, String) -> Unit = { _, _, _, _, _ -> },
    onClearCollateralError: () -> Unit = {},
    onSignSelectedIpAsset: () -> Unit = {},
    onOpenAdminDiagnostics: () -> Unit = {},
    visualWorldsState: VisualWorldsUiState = VisualWorldsUiState(),
    onSelectVisualWorldFilter: (VisualWorldFilter) -> Unit = {},
    onSelectVisualWorldLayoutMode: (VisualWorldGridLayoutMode) -> Unit = {},
    onSelectVisualWorld: (AnimatedVisualWorld?) -> Unit = {},
    onToggleVisualWorldPlay: () -> Unit = {},
    onChangeVisualWorldSpeed: (Float) -> Unit = {},
    onTuneVisualWorldFrequency: (String?) -> Unit = {},
    onSyncFirebaseStorageCdn: () -> Unit = {},
    onAddCustomStorageAsset: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var expandedTxId by remember { mutableStateOf<String?>(null) }
    var manageAssetsMode by remember { mutableStateOf(false) }
    var editingAsset by remember { mutableStateOf<VerifiedAssetRecord?>(null) }
    var selectedNexusPillar by remember { mutableStateOf("ALL") }
    var showAllBaseScanTxs by remember { mutableStateOf(false) }

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            onImportLedgerCsv(uri)
        }
    }

    val visibleAssets = remember(verifiedAssets, manageAssetsMode) {
        if (manageAssetsMode) verifiedAssets else verifiedAssets.filter { it.isVisible }
    }
    val totalAssetValuation = remember(visibleAssets) {
        visibleAssets.sumOf { it.valuationUsd }
    }

    val filteredEntries = remember(ledgerEntries, selectedAuditRail, selectedAuditCategory) {
        ledgerEntries.filter { entry ->
            (selectedAuditRail == null || entry.rail == selectedAuditRail) &&
                (selectedAuditCategory == null || entry.category == selectedAuditCategory)
        }
    }

    val availableRails = remember(ledgerEntries) {
        ledgerEntries.map { it.rail }.distinct().sorted()
    }
    val availableCategories = remember(ledgerEntries) {
        ledgerEntries.map { it.category }.distinct().sorted()
    }
    val totalVolumeUsd = remember(filteredEntries) {
        filteredEntries.sumOf { it.amountUsd }
    }
    val recipeCategories = remember(recipeDeeds) {
        listOf("ALL", "FEATURED") + recipeDeeds.map { it.category }.distinct()
    }
    val filteredRecipes = remember(recipeDeeds, selectedRecipeCategory) {
        when (selectedRecipeCategory) {
            "ALL" -> recipeDeeds
            "FEATURED" -> recipeDeeds.filter { it.category != "IP & Patent Asset" }
            else -> recipeDeeds.filter { it.category == selectedRecipeCategory }
        }
    }
    val totalRecipeValuation = remember(filteredRecipes) {
        filteredRecipes.sumOf { it.valuationUsd }
    }
    val totalRecipeConsideration = remember(filteredRecipes) {
        filteredRecipes.sumOf { it.considerationBorrowedUsd }
    }
    val nexusPillars = remember {
        listOf("ALL", "Intelligence", "Creation", "Value", "Physical Luxury", "Core")
    }
    val filteredNexusModules = remember(selectedNexusPillar) {
        if (selectedNexusPillar == "ALL") {
            AnikaSeedData.nexusModules
        } else {
            AnikaSeedData.nexusModules.filter { it.pillar == selectedNexusPillar }
        }
    }
    val filteredBaseScanTxs = remember(selectedBaseTxFilter) {
        when (selectedBaseTxFilter) {
            "RECENT" -> AnikaSeedData.baseScanLatest25Txs.filter { it.age.contains("hrs") }
            "2D" -> AnikaSeedData.baseScanLatest25Txs.filter { it.age == "2 days ago" }
            "NAMED" -> AnikaSeedData.baseScanLatest25Txs.filter { it.isNamedTarget }
            else -> AnikaSeedData.baseScanLatest25Txs
        }
    }
    val numberFormatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    @OptIn(ExperimentalMaterial3Api::class)
    val pullToRefreshState = rememberPullToRefreshState()

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        @OptIn(ExperimentalMaterial3Api::class)
        PullToRefreshBox(
            isRefreshing = visualWorldsState.isSyncingCdn,
            onRefresh = onSyncFirebaseStorageCdn,
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = visualWorldsState.isSyncingCdn,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .testTag("visual_worlds_pull_refresh_indicator"),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    color = brand.emerald,
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("visual_worlds_pull_to_refresh"),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
                    .align(Alignment.TopCenter)
                    .testTag("worlds_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            item(key = "worlds_header") {
                Column {
                    Text(
                        text = "VISUAL WORLDS & STORY",
                        style = MaterialTheme.typography.labelMedium,
                        color = brand.violet,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Animated Series & Creative Projects",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Original character concepts, episodic animation arcs, and multimedia worlds built under Anika Incorporated.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "worlds_hero_art") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_visual_worlds),
                                contentDescription = stringResource(R.string.cd_visual_worlds),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(brand.heroScrimTop, brand.heroScrimBottom)
                                        )
                                    ),
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = brand.violetContainer.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(14.dp),
                            ) {
                                Text(
                                    text = "ANIKA INCORPORATED • STORY STUDIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.violet,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Where Frequency Becomes Narrative",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Directed by Leonard Garcia (@ANIKA_INC_), blending animated series worldbuilding with 432 Hz / 528 Hz sound design.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "animated_visual_worlds_grid_showcase") {
                AnimatedVisualWorldsGridSection(
                    state = visualWorldsState,
                    onSelectFilter = onSelectVisualWorldFilter,
                    onSelectLayoutMode = onSelectVisualWorldLayoutMode,
                    onSelectWorld = onSelectVisualWorld,
                    onTogglePlay = onToggleVisualWorldPlay,
                    onChangeSpeed = onChangeVisualWorldSpeed,
                    onTuneFrequency = onTuneVisualWorldFrequency,
                    onSyncCdn = onSyncFirebaseStorageCdn,
                    onAddCustomAsset = onAddCustomStorageAsset,
                    onCopyText = onCopyIdentifier,
                )
            }

            items(
                items = AnikaSeedData.worldProjects,
                key = { it.id },
            ) { project ->
                WorldProjectCard(project = project)
            }

            item(key = "onchain_systems_header") {
                Spacer(modifier = Modifier.height(4.dp))
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Onchain Systems & IP",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = stringResource(R.string.base_mainnet_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Text(
                        text = "Garcia Unified Architecture • leonardg.base.eth",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "base_ip_hierarchy_card") {
                BaseIpHierarchyCard(
                    snapshot = baseIpHierarchy,
                    collateralState = ipCollateralState,
                    linkedWalletAddress = walletState.linkedAddress,
                    onSelectAsset = onSelectCollateralAsset,
                    onVerifyTokenCollateral = onVerifyTokenCollateral,
                    onCopyIdentifier = onCopyIdentifier,
                    onOpenUrl = onOpenUrl,
                    walletState = walletState,
                    onConnectWallet = onConnectCoinbaseWallet,
                    onDisconnectWallet = onDisconnectCoinbaseWallet,
                    onInstallCoinbaseWallet = {
                        onOpenUrl(CoinbaseWalletManager.COINBASE_WALLET_PLAY_STORE_URL)
                    },
                    onSignSelectedIpAsset = onSignSelectedIpAsset,
                )
            }

            item(key = "collateral_lending_panel") {
                CollateralLendingPanel(
                    collateralState = ipCollateralState,
                    linkedWalletAddress = walletState.linkedAddress,
                    onComputeValuation = onComputeIpValuation,
                    onVerifyAndLockValuation = onVerifyAndLockValuation,
                    onValidateLocalDrawdown = onValidateLocalDrawdown,
                    onExecuteRemoteAuth = onExecuteRemoteAuth,
                    onExecuteRemoteWithdraw = onExecuteRemoteWithdraw,
                    onClearError = onClearCollateralError,
                    onOpenBlueprint = onOpenAdminDiagnostics,
                )
            }

            item(key = "public_base_identity_card") {
                PublicBaseIdentityCard(
                    onCopyAddress = {
                        onCopyIdentifier("Base Public Address", AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
                    },
                    onCopyBasename = {
                        onCopyIdentifier("Basename", AnikaSeedData.profile.ensName)
                    },
                    onOpenBaseProfile = { onOpenUrl(AnikaSeedData.BASE_NAME_PROFILE_URL) },
                    onOpenCoinbaseProfile = { onOpenUrl(AnikaSeedData.COINBASE_WALLET_PROFILE_URL) },
                    onOpenBaseScan = { onOpenUrl(AnikaSeedData.VALIDATOR_BASESCAN_URL) },
                    onOpenQr = onOpenBaseQr,
                )
            }

            item(key = "basescan_explorer_card") {
                BaseScanExplorerCard(
                    overview = baseScanOverview,
                    isSyncing = baseScanSyncing,
                    syncError = baseScanSyncError,
                    selectedFilter = selectedBaseTxFilter,
                    filteredTxs = filteredBaseScanTxs,
                    showAllTxs = showAllBaseScanTxs,
                    onRefreshRpc = onRefreshBaseRpc,
                    onSelectFilter = onSelectBaseTxFilter,
                    onToggleShowAll = { showAllBaseScanTxs = !showAllBaseScanTxs },
                    onCopyIdentifier = onCopyIdentifier,
                    onOpenUrl = onOpenUrl,
                )
            }

            item(key = "eth_price_tracker_card") {
                EthPriceTrackerCard(
                    priceState = ethPriceState,
                    alerts = ethPriceAlerts,
                    onFetchPrice = onFetchEthPrice,
                    onToggleAutoTrack = onToggleAutoTrackPrice,
                    onUpdateCustomRpcUrl = onUpdateCustomRpcUrl,
                    onAddAlert = onAddEthPriceAlert,
                    onToggleAlert = onToggleEthPriceAlert,
                    onDeleteAlert = onDeleteEthPriceAlert,
                    onDismissBanner = onDismissEthAlertBanner,
                )
            }

            item(key = "agent_wallet_trade_card") {
                AgentWalletTradeCard(
                    agentState = agentWalletState,
                    proposals = agentTradeProposals,
                    ethUsdPrice = ethPriceState.currentPriceUsd,
                    onToggleLiveMode = onToggleAgentLiveMode,
                    onRunAgent = onRunTradeAgent,
                    onApproveProposal = onApproveTradeProposal,
                    onRejectProposal = onRejectTradeProposal,
                    onDeleteProposal = onDeleteTradeProposal,
                    onDismissError = onDismissAgentError,
                    linkedWalletAddress = walletState.linkedAddress,
                    onSelectVolumeTier = onSelectAgentVolumeTier,
                    onSyncCoinbasePayout = onSyncCoinbaseWalletPayout,
                )
            }

            item(key = "coinbase_wallet_verification_card") {
                CoinbaseWalletVerificationCard(
                    walletState = walletState,
                    onConnectWallet = onConnectCoinbaseWallet,
                    onDisconnectWallet = onDisconnectCoinbaseWallet,
                    onInstallCoinbaseWallet = {
                        onOpenUrl(CoinbaseWalletManager.COINBASE_WALLET_PLAY_STORE_URL)
                    },
                    onSelectAsset = onSelectVerifiableAsset,
                    onSignOwnership = onSignOwnershipWithWallet,
                    onOpenManualVerify = onOpenManualVerifyDialog,
                )
            }

            items(
                items = ownershipAttestations,
                key = { "attestation_${it.id}" },
            ) { attestation ->
                OwnershipAttestationCard(
                    attestation = attestation,
                    onCopySignature = {
                        onCopyIdentifier("${attestation.assetTitle} Proof", attestation.signatureHex)
                    },
                    onDelete = { onDeleteAttestation(attestation.id) },
                )
            }

            item(key = "nexus_engine_header") {
                Spacer(modifier = Modifier.height(4.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("nexus_engine_header"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ANIKA INC UNIFIED v14",
                                style = MaterialTheme.typography.labelMedium,
                                color = brand.amber,
                            )
                            Text(
                                text = "NEXUS ENGINE • 4-Pillar Architecture",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${filteredNexusModules.size} of ${AnikaSeedData.nexusModules.size} modules • leonardg.base.eth",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        nexusPillars.forEach { pillar ->
                            val label = if (pillar == "ALL") {
                                "All (${AnikaSeedData.nexusModules.size})"
                            } else {
                                pillar
                            }
                            FilterChip(
                                selected = selectedNexusPillar == pillar,
                                onClick = { selectedNexusPillar = pillar },
                                label = { Text(label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("nexus_pillar_$pillar"),
                            )
                        }
                    }
                }
            }

            items(
                items = filteredNexusModules,
                key = { "nexus_${it.id}" },
            ) { nexusModule ->
                NexusModuleCard(module = nexusModule)
            }

            items(
                items = AnikaSeedData.architectureModules,
                key = { it.id },
            ) { module ->
                ArchitectureModuleCard(
                    module = module,
                    onOpenExplorer = { onOpenUrl(module.explorerUrl) },
                    onCopyIdentifier = { onCopyIdentifier("Anika Inc ID", module.identifier) },
                )
            }

            item(key = "base_contracts_header") {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BASE MAINNET • CHAIN ID 8453",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Base Mainnet Smart Contracts",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Validator: leonardg.base.eth",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = { onOpenUrl(AnikaSeedData.VALIDATOR_BASESCAN_URL) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_validator_basescan"),
                    ) {
                        Text("Validator")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open Validator on BaseScan",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            items(
                items = AnikaSeedData.anikaBaseContracts,
                key = { "contract_${it.address}" },
            ) { spec ->
                BaseContractCard(
                    spec = spec,
                    onCopyAddress = { onCopyIdentifier("${spec.name} Address", spec.address) },
                    onOpenBaseScan = { onOpenUrl(spec.baseScanUrl) },
                )
            }

            item(key = "verified_assets_header") {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "VERIFIED DOCKETS & RECEIPTS",
                            style = MaterialTheme.typography.labelMedium,
                            color = brand.emerald,
                        )
                        Text(
                            text = "IP Dockets & Conveyance Records",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${visibleAssets.size} instruments • $${numberFormatter.format(totalAssetValuation)} USD",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = { manageAssetsMode = !manageAssetsMode },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manage_assets_button"),
                    ) {
                        Icon(
                            imageVector = if (manageAssetsMode) Icons.Filled.Check else Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (manageAssetsMode) "Done" else "Edit")
                    }
                }
            }

            items(
                items = visibleAssets,
                key = { "asset_${it.id}" },
            ) { asset ->
                VerifiedAssetCard(
                    record = asset,
                    formattedValuation = numberFormatter.format(asset.valuationUsd),
                    isEditMode = manageAssetsMode,
                    onToggleVisibility = { onToggleAssetVisibility(asset) },
                    onEdit = { editingAsset = asset },
                    onCopyReference = { onCopyIdentifier(asset.docketOrReceipt, asset.referenceHash) },
                    onOpenExplorer = { url -> onOpenUrl(url) },
                )
            }

            item(key = "recipe_deed_header") {
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("recipe_deed_header"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "GUA RECIPE DEED REGISTRY (2026)",
                                style = MaterialTheme.typography.labelMedium,
                                color = brand.amber,
                            )
                            Text(
                                text = "GUA Recipe Deed Registry (2026)",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${filteredRecipes.size} records • $${numberFormatter.format(totalRecipeValuation)} USD Valuation",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Consideration/Borrowed: $${numberFormatter.format(totalRecipeConsideration)} USD",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        recipeCategories.forEach { cat ->
                            val chipLabel = when (cat) {
                                "ALL" -> "All (${recipeDeeds.size})"
                                "FEATURED" -> "Featured Deeds & Credit"
                                else -> cat
                            }
                            FilterChip(
                                selected = selectedRecipeCategory == cat,
                                onClick = { onSelectRecipeCategory(cat) },
                                label = { Text(chipLabel) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("recipe_filter_$cat"),
                            )
                        }
                    }
                }
            }

            items(
                items = filteredRecipes,
                key = { "recipe_${it.id}" },
            ) { deed ->
                RecipeDeedCard(
                    entry = deed,
                    formattedValuation = numberFormatter.format(deed.valuationUsd),
                    formattedConsideration = numberFormatter.format(deed.considerationBorrowedUsd),
                    onCopyDeedId = { onCopyIdentifier(deed.id, deed.deedIdentifier) },
                )
            }

            item(key = "nexus_ledger_audit_header") {
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NEXUS LEDGER AUDIT",
                                style = MaterialTheme.typography.labelMedium,
                                color = brand.cyan,
                            )
                            Text(
                                text = "Provenance & Settlement Log",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${filteredEntries.size} records • $${numberFormatter.format(totalVolumeUsd)} USD",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                csvPickerLauncher.launch(
                                    arrayOf("text/csv", "text/comma-separated-values", "*/*")
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("import_ledger_csv_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.UploadFile,
                                contentDescription = "Import CSV",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Import CSV")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedAuditRail == null && selectedAuditCategory == null,
                            onClick = {
                                onSelectAuditRail(null)
                                onSelectAuditCategory(null)
                            },
                            label = { Text("All (${ledgerEntries.size})") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("audit_filter_all"),
                        )
                        availableRails.forEach { rail ->
                            FilterChip(
                                selected = selectedAuditRail == rail,
                                onClick = { onSelectAuditRail(rail) },
                                label = { Text(rail) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("audit_rail_$rail"),
                            )
                        }
                        availableCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedAuditCategory == cat,
                                onClick = { onSelectAuditCategory(cat) },
                                label = { Text(cat) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("audit_cat_$cat"),
                            )
                        }
                    }
                }
            }

            items(
                items = filteredEntries,
                key = { it.transactionId },
            ) { entry ->
                val isExpanded = expandedTxId == entry.transactionId
                LedgerAuditCard(
                    entry = entry,
                    formattedAmount = numberFormatter.format(entry.amountUsd),
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        expandedTxId = if (isExpanded) null else entry.transactionId
                    },
                    onCopyHash = { label, value ->
                        onCopyIdentifier(label, value)
                    },
                    onOpenBaseScan = { txHash ->
                        onOpenUrl("https://basescan.org/tx/$txHash")
                    },
                )
            }
        }
        }
    }

    editingAsset?.let { asset ->
        VerifiedAssetEditorDialog(
            initialRecord = asset,
            onDismiss = { editingAsset = null },
            onSave = { updated ->
                onSaveAssetRecord(updated)
                editingAsset = null
            },
        )
    }

    if (walletState.showManualVerifyDialog) {
        ManualSignatureVerificationDialog(
            walletState = walletState,
            onCopyChallenge = { challenge ->
                onCopyIdentifier("EIP-191 Challenge", challenge)
            },
            onDismiss = onDismissManualVerifyDialog,
            onVerify = onVerifyManualSignature,
        )
    }
}

@Composable
private fun LedgerAuditCard(
    entry: LedgerAuditEntry,
    formattedAmount: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onCopyHash: (String, String) -> Unit,
    onOpenBaseScan: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isVerifiedAudit = entry.status == "VERIFIED_AUDIT"
    val statusColor = if (isVerifiedAudit) brand.emerald else MaterialTheme.colorScheme.primary
    val statusContainer = if (isVerifiedAudit) brand.emeraldContainer else MaterialTheme.colorScheme.primaryContainer
    val railColor = when (entry.rail) {
        "BASE_L2_ROLLUP" -> brand.cyan
        "FEDNOW" -> brand.amber
        else -> brand.violet
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpanded || isVerifiedAudit) statusColor.copy(alpha = 0.5f) else brand.cardBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onToggleExpand)
            .testTag("audit_card_${entry.transactionId}"),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "#${entry.seq} • ${entry.transactionId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusContainer.copy(alpha = 0.8f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isVerifiedAudit) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = entry.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                            )
                        }
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse audit proof" else "Expand audit proof",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${entry.sourceNode} → ${entry.targetNode}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$$formattedAmount",
                    style = MaterialTheme.typography.titleMedium,
                    color = statusColor,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = railColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = entry.rail,
                        style = MaterialTheme.typography.labelSmall,
                        color = railColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = "${entry.category} • Block ${entry.block}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Spacer(modifier = Modifier.height(2.dp))
                    HorizontalDivider(color = brand.cardBorder)
                    Text(
                        text = "Timestamp: ${entry.timestamp} UTC",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    HashCopyRow(
                        label = "TxHash",
                        value = entry.txHash,
                        testTag = "copy_txhash_${entry.transactionId}",
                        onCopy = { onCopyHash("TxHash", entry.txHash) },
                    )

                    HashCopyRow(
                        label = "MerkleProof",
                        value = entry.merkleProof,
                        testTag = "copy_merkle_${entry.transactionId}",
                        onCopy = { onCopyHash("MerkleProof", entry.merkleProof) },
                    )

                    if (entry.rail == "BASE_L2_ROLLUP") {
                        OutlinedButton(
                            onClick = { onOpenBaseScan(entry.txHash) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("basescan_tx_${entry.transactionId}"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("View Tx on BaseScan")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BaseContractCard(
    spec: BaseContractSpec,
    onCopyAddress: () -> Unit,
    onOpenBaseScan: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("contract_card_${spec.name}"),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = spec.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = spec.tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onCopyAddress,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("copy_contract_${spec.name}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy ${spec.name} address",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onOpenBaseScan,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_contract_${spec.name}"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open ${spec.name} on BaseScan",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Text(
                text = spec.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = spec.address,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HashCopyRow(
    label: String,
    value: String,
    testTag: String,
    onCopy: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(testTag),
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy $label",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun WorldProjectCard(project: WorldProject) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("world_card_${project.id}"),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brand.violetContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = project.title,
                    tint = brand.violet,
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.arcLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.violet,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = project.synopsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = project.medium,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchitectureModuleCard(
    module: ArchitectureModule,
    onOpenExplorer: () -> Unit,
    onCopyIdentifier: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isVault = module.tag == "VAULT"
    val accent = if (isVault) brand.violet else MaterialTheme.colorScheme.primary
    val accentContainer = if (isVault) brand.violetContainer else MaterialTheme.colorScheme.primaryContainer

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("arch_card_${module.id}"),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isVault) Icons.Filled.AccountBalance else Icons.Filled.Token,
                            contentDescription = module.title,
                            tint = accent,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = module.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = module.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = accent,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentContainer,
                ) {
                    Text(
                        text = module.tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = module.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onCopyIdentifier,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("copy_arch_${module.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy ID")
                }

                Button(
                    onClick = onOpenExplorer,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("open_explorer_${module.id}"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Explorer")
                }
            }
        }
    }
}

@Composable
private fun VerifiedAssetCard(
    record: VerifiedAssetRecord,
    formattedValuation: String,
    isEditMode: Boolean,
    onToggleVisibility: () -> Unit,
    onEdit: () -> Unit,
    onCopyReference: () -> Unit,
    onOpenExplorer: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isPaidInFull = record.statusBadge.contains("PAID", ignoreCase = true)
    val accent = if (isPaidInFull) brand.amber else brand.emerald
    val accentContainer = if (isPaidInFull) brand.amberContainer else brand.emeraldContainer

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (record.isVisible) 1f else 0.45f)
            .testTag("asset_card_${record.id}"),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = record.docketOrReceipt,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentContainer,
                    ) {
                        Text(
                            text = record.statusBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    val lifecycleStatus = record.status.ifBlank { "Verified" }
                    val lifeColor = when (lifecycleStatus.uppercase()) {
                        "STAGED" -> brand.amber
                        "VERIFIED" -> brand.emerald
                        "ACTIVE" -> brand.cyan
                        else -> brand.violet
                    }
                    val lifeContainer = when (lifecycleStatus.uppercase()) {
                        "STAGED" -> brand.amberContainer
                        "VERIFIED" -> brand.emeraldContainer
                        "ACTIVE" -> brand.cyanContainer
                        else -> brand.violetContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = lifeContainer,
                    ) {
                        Text(
                            text = lifecycleStatus.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = lifeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$$formattedValuation",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                )
            }

            Text(
                text = record.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = record.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = "${record.secondaryValueLabel} • ${record.dateLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            Text(
                text = "Anchor: ${record.anchorOrSigner}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = record.referenceHash,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onCopyReference,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("copy_asset_${record.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy ${record.docketOrReceipt} reference",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    val url = record.explorerUrl
                    if (!url.isNullOrBlank()) {
                        IconButton(
                            onClick = { onOpenExplorer(url) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_asset_${record.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open ${record.docketOrReceipt} explorer",
                                modifier = Modifier.size(18.dp),
                                tint = accent,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isEditMode) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = brand.cardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (record.isVisible) "Visible on docket" else "Hidden from docket",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onToggleVisibility,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("toggle_asset_${record.id}"),
                            ) {
                                Icon(
                                    imageVector = if (record.isVisible) {
                                        Icons.Filled.Visibility
                                    } else {
                                        Icons.Filled.VisibilityOff
                                    },
                                    contentDescription = if (record.isVisible) {
                                        "Hide ${record.docketOrReceipt}"
                                    } else {
                                        "Show ${record.docketOrReceipt}"
                                    },
                                    tint = if (record.isVisible) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_asset_${record.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit ${record.docketOrReceipt}",
                                    tint = MaterialTheme.colorScheme.onSurface,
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
private fun VerifiedAssetEditorDialog(
    initialRecord: VerifiedAssetRecord,
    onDismiss: () -> Unit,
    onSave: (VerifiedAssetRecord) -> Unit,
) {
    var title by remember(initialRecord) { mutableStateOf(initialRecord.title) }
    var subtitle by remember(initialRecord) { mutableStateOf(initialRecord.subtitle) }
    var docketOrReceipt by remember(initialRecord) { mutableStateOf(initialRecord.docketOrReceipt) }
    var valuationInput by remember(initialRecord) { mutableStateOf(initialRecord.valuationUsd.toString()) }
    var secondaryValueLabel by remember(initialRecord) { mutableStateOf(initialRecord.secondaryValueLabel) }
    var statusBadge by remember(initialRecord) { mutableStateOf(initialRecord.statusBadge) }
    var assetStatus by remember(initialRecord) { mutableStateOf(initialRecord.status) }
    var referenceHash by remember(initialRecord) { mutableStateOf(initialRecord.referenceHash) }
    var explorerUrl by remember(initialRecord) { mutableStateOf(initialRecord.explorerUrl.orEmpty()) }

    val parsedValuation = valuationInput.trim().toLongOrNull()
    val canSave = title.isNotBlank() && docketOrReceipt.isNotBlank() && parsedValuation != null

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LocalAnikaBrandColors.current.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Edit Verified Record",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close record editor",
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("asset_editor_title_input"),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtitle / Specs") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = docketOrReceipt,
                    onValueChange = { docketOrReceipt = it },
                    label = { Text("Docket or Receipt ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = valuationInput,
                    onValueChange = { valuationInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Valuation (USD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = secondaryValueLabel,
                    onValueChange = { secondaryValueLabel = it },
                    label = { Text("Crypto / Secondary Value") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = statusBadge,
                    onValueChange = { statusBadge = it },
                    label = { Text("Status Badge") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = referenceHash,
                    onValueChange = { referenceHash = it },
                    label = { Text("Reference / Tx Hash") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = explorerUrl,
                    onValueChange = { explorerUrl = it },
                    label = { Text("Explorer URL (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Lifecycle Status (Staged / Verified / Active / Archived)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("Staged", "Verified", "Active", "Archived").forEach { st ->
                        FilterChip(
                            selected = assetStatus.equals(st, ignoreCase = true),
                            onClick = { assetStatus = st },
                            label = { Text(st) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (parsedValuation != null) {
                                onSave(
                                    initialRecord.copy(
                                        title = title.trim(),
                                        subtitle = subtitle.trim(),
                                        docketOrReceipt = docketOrReceipt.trim(),
                                        valuationUsd = parsedValuation,
                                        secondaryValueLabel = secondaryValueLabel.trim(),
                                        statusBadge = statusBadge.trim(),
                                        status = assetStatus.trim().ifBlank { "Verified" },
                                        referenceHash = referenceHash.trim(),
                                        explorerUrl = explorerUrl.trim().ifBlank { null },
                                    )
                                )
                            }
                        },
                        enabled = canSave,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("asset_editor_save_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeDeedCard(
    entry: RecipeDeedEntry,
    formattedValuation: String,
    formattedConsideration: String,
    onCopyDeedId: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isFeatured = entry.category != "IP & Patent Asset"
    val accent = when (entry.category) {
        "Real Estate Deed" -> brand.emerald
        "Luxury Supercar MSO" -> brand.amber
        "Trust & Credit Reserve" -> brand.violet
        else -> MaterialTheme.colorScheme.primary
    }
    val accentContainer = when (entry.category) {
        "Real Estate Deed" -> brand.emeraldContainer
        "Luxury Supercar MSO" -> brand.amberContainer
        "Trust & Credit Reserve" -> brand.violetContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isFeatured) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isFeatured) 1.5.dp else 1.dp,
            color = if (isFeatured) accent.copy(alpha = 0.65f) else brand.cardBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recipe_card_${entry.id}"),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentContainer,
                    ) {
                        Text(
                            text = entry.id,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    if (isFeatured) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = "FEATURED",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$$formattedValuation",
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                )
            }

            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = "${entry.category} • ${entry.date} • Grantee: ${entry.grantee}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = "Consideration/Borrowed: $$formattedConsideration USD",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = entry.settlementRail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = entry.deedIdentifier,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onCopyDeedId,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("copy_recipe_${entry.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy deed identifier",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicBaseIdentityCard(
    onCopyAddress: () -> Unit,
    onCopyBasename: () -> Unit,
    onOpenBaseProfile: () -> Unit,
    onOpenCoinbaseProfile: () -> Unit,
    onOpenBaseScan: () -> Unit,
    onOpenQr: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("public_base_identity_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PUBLIC BASE IDENTITY • READ-ONLY",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                    )
                    Text(
                        text = AnikaSeedData.profile.ensName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = onCopyBasename,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("copy_canonical_ens"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy leonardg.base.eth",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Text(
                text = "Read-only Base Mainnet (8453) profile & address handoff. Copy or scan externally — no in-app wallet connection or transaction signing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HashCopyRow(
                label = "Base Mainnet Public Address",
                value = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                testTag = "copy_public_base_address",
                onCopy = onCopyAddress,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenBaseProfile,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("open_base_profile"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Base.org", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onOpenBaseScan,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("open_base_explorer"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("BaseScan", maxLines = 1)
                }

                Button(
                    onClick = onOpenQr,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("open_base_qr_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCode2,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("QR", maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = onOpenCoinbaseProfile,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("open_coinbase_profile_btn"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Coinbase Wallet Profile (0x2E85…dF16)")
            }
        }
    }
}

@Composable
private fun NexusModuleCard(module: NexusEngineModule) {
    val brand = LocalAnikaBrandColors.current
    val accent = when (module.pillar) {
        "Intelligence" -> brand.cyan
        "Creation" -> brand.violet
        "Value" -> MaterialTheme.colorScheme.primary
        "Physical Luxury" -> brand.amber
        else -> brand.emerald
    }
    val accentContainer = when (module.pillar) {
        "Intelligence" -> brand.cyanContainer
        "Creation" -> brand.violetContainer
        "Value" -> MaterialTheme.colorScheme.primaryContainer
        "Physical Luxury" -> brand.amberContainer
        else -> brand.emeraldContainer
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("nexus_card_${module.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accentContainer,
                    ) {
                        Text(
                            text = module.pillar.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = module.specLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = module.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = module.roleSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CoinbaseWalletVerificationCard(
    walletState: WalletVerificationUiState,
    onConnectWallet: () -> Unit,
    onDisconnectWallet: () -> Unit,
    onInstallCoinbaseWallet: () -> Unit,
    onSelectAsset: (VerifiableAssetOption) -> Unit,
    onSignOwnership: () -> Unit,
    onOpenManualVerify: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isLinked = !walletState.linkedAddress.isNullOrBlank()
    val matchesTreasury = walletState.linkedAddress?.equals(
        AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
        ignoreCase = true,
    ) == true

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isLinked) brand.emerald.copy(alpha = 0.65f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coinbase_wallet_verification_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                            .background(if (isLinked) brand.emeraldContainer else MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isLinked) Icons.Filled.VerifiedUser else Icons.Filled.AccountBalanceWallet,
                            contentDescription = "Coinbase Wallet ownership verification",
                            tint = if (isLinked) brand.emerald else MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "COINBASE WALLET • EIP-191 OWNERSHIP",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLinked) brand.emerald else MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Verify On-Chain Asset Ownership",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isLinked) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = if (isLinked) "LINKED" else "UNLINKED",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLinked) brand.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (isLinked) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer.copy(alpha = 0.35f),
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
                            Text(
                                text = "Linked Signer (Chain ${walletState.networkId})",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.emerald,
                            )
                            if (matchesTreasury) {
                                Text(
                                    text = "Matches leonardg.base.eth",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.emerald,
                                )
                            }
                        }
                        Text(
                            text = walletState.linkedAddress.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                Text(
                    text = "Link your Coinbase Wallet (org.toshi) to sign an EIP-191 personal_sign challenge proving ownership of Anika Base Mainnet assets, or verify an existing ECDSA signature.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = "Select Asset to Verify",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnikaSeedData.verifiableAssetOptions.forEach { option ->
                    FilterChip(
                        selected = walletState.selectedAsset.id == option.id,
                        onClick = { onSelectAsset(option) },
                        label = { Text(option.title) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("verify_asset_chip_${option.id}"),
                    )
                }
            }

            if (!walletState.lastError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = walletState.lastError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!isLinked) {
                    Button(
                        onClick = onConnectWallet,
                        enabled = !walletState.isConnecting,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("link_coinbase_wallet_button"),
                    ) {
                        if (walletState.isConnecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Link Coinbase Wallet", maxLines = 1)
                        }
                    }
                } else {
                    Button(
                        onClick = onSignOwnership,
                        enabled = !walletState.isSigning,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("sign_ownership_button"),
                    ) {
                        if (walletState.isSigning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign & Verify", maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = onDisconnectWallet,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("disconnect_wallet_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LinkOff,
                            contentDescription = "Disconnect Coinbase Wallet",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenManualVerify,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("manual_verify_signature_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Verify Existing Signature", maxLines = 1)
                }

                if (!walletState.isCoinbaseWalletInstalled) {
                    FilledTonalButton(
                        onClick = onInstallCoinbaseWallet,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("install_coinbase_wallet_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Get Wallet", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnershipAttestationCard(
    attestation: OwnershipAttestation,
    onCopySignature: () -> Unit,
    onDelete: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("attestation_card_${attestation.id}"),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = brand.emeraldContainer,
                    ) {
                        Text(
                            text = "VERIFIED • ECDSA",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    if (attestation.matchesAnikaTreasury) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "leonardg.base.eth",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_attestation_${attestation.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Remove ownership proof",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = attestation.assetTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Signer: ${attestation.recoveredAddress}",
                style = MaterialTheme.typography.bodySmall,
                color = brand.emerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Verified UTC: ${attestation.verifiedAtUtc}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HashCopyRow(
                label = "personal_sign Signature",
                value = attestation.signatureHex,
                testTag = "copy_attestation_${attestation.id}",
                onCopy = onCopySignature,
            )
        }
    }
}

@Composable
private fun ManualSignatureVerificationDialog(
    walletState: WalletVerificationUiState,
    onCopyChallenge: (String) -> Unit,
    onDismiss: () -> Unit,
    onVerify: (String, String, String) -> Unit,
) {
    var signerAddress by remember(walletState.linkedAddress) {
        mutableStateOf(walletState.linkedAddress ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
    }
    var challengeMessage by remember(walletState.lastChallengeMessage) {
        mutableStateOf(walletState.lastChallengeMessage.orEmpty())
    }
    var signatureHex by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LocalAnikaBrandColors.current.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Verify EIP-191 Signature",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close signature verification dialog",
                        )
                    }
                }

                Text(
                    text = "Verify any personal_sign ECDSA signature signed by your Coinbase Wallet for ${walletState.selectedAsset.title}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = signerAddress,
                    onValueChange = { signerAddress = it },
                    label = { Text("Expected Signer Address (0x...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_signer_address_input"),
                )

                OutlinedTextField(
                    value = challengeMessage,
                    onValueChange = { challengeMessage = it },
                    label = { Text("Signed Challenge Message") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_challenge_input"),
                )

                OutlinedButton(
                    onClick = { onCopyChallenge(challengeMessage) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Challenge to Sign in Coinbase Wallet")
                }

                OutlinedTextField(
                    value = signatureHex,
                    onValueChange = { signatureHex = it },
                    label = { Text("ECDSA Signature Hex (0x...)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_signature_hex_input"),
                )

                if (!walletState.lastError.isNullOrBlank()) {
                    Text(
                        text = walletState.lastError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onVerify(signerAddress, challengeMessage, signatureHex) },
                        enabled = signerAddress.isNotBlank() && challengeMessage.isNotBlank() && signatureHex.isNotBlank(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manual_verify_submit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verify Proof")
                    }
                }
            }
        }
    }
}

@Composable
private fun BaseScanExplorerCard(
    overview: BaseScanAddressOverview,
    isSyncing: Boolean,
    syncError: String?,
    selectedFilter: String,
    filteredTxs: List<BaseScanTxEntry>,
    showAllTxs: Boolean,
    onRefreshRpc: () -> Unit,
    onSelectFilter: (String) -> Unit,
    onToggleShowAll: () -> Unit,
    onCopyIdentifier: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val visibleTxs = if (showAllTxs) filteredTxs else filteredTxs.take(4)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("basescan_explorer_card"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BASESCAN • ADDRESS OVERVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                    Text(
                        text = "${overview.basename} (${overview.syncSourceLabel})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                FilledTonalButton(
                    onClick = onRefreshRpc,
                    enabled = !isSyncing,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sync_base_rpc_button"),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Sync Live Base RPC",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sync RPC", maxLines = 1)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "ETH Balance",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = overview.ethBalanceLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = overview.ethValueLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Transactions Sent",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${overview.totalTransactions} total txs",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Latest ${overview.latestTxAge} • First ${overview.firstTxAge}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            overview.eip7702DelegatedTo?.let { delegateAddress ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "EIP-7702 Authority • Delegated To",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            TextButton(
                                onClick = { onOpenUrl("https://basescan.org/address/$delegateAddress") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_eip7702_delegate_basescan"),
                            ) {
                                Text("Inspect", maxLines = 1)
                            }
                        }
                        HashCopyRow(
                            label = "Delegate Contract",
                            value = delegateAddress,
                            testTag = "copy_eip7702_delegate",
                            onCopy = { onCopyIdentifier("EIP-7702 Delegate", delegateAddress) },
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.amberContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("basescan_security_notice"),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = "BaseScan provenance warning",
                        tint = brand.amber,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Funded By: ${overview.fundedByLabel} (${overview.fundedByAge})",
                            style = MaterialTheme.typography.labelMedium,
                            color = brand.amber,
                        )
                        Text(
                            text = "EIP-7702 delegation is active and 25 recent 0 ETH outbound transfers appear on BaseScan. Review authorizations before signing approvals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (!syncError.isNullOrBlank()) {
                Text(
                    text = "RPC sync note: $syncError",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            HorizontalDivider(color = brand.cardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Latest ${AnikaSeedData.baseScanLatest25Txs.size} of ${overview.totalTransactions} Transactions",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(
                    onClick = { onOpenUrl(AnikaSeedData.VALIDATOR_BASESCAN_URL) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("View All", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val filterChips = listOf(
                    "ALL" to "All (${AnikaSeedData.baseScanLatest25Txs.size})",
                    "RECENT" to "5–14 hrs ago",
                    "2D" to "2 days ago",
                    "NAMED" to "Named / Tokens",
                )
                filterChips.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { onSelectFilter(key) },
                        label = { Text(label) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("basescan_tx_filter_$key"),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                visibleTxs.forEach { tx ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (tx.isNamedTarget) brand.amber.copy(alpha = 0.5f) else brand.cardBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("basescan_tx_row_${tx.txHash}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${tx.action} • ${tx.direction} • ${tx.age}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (tx.isNamedTarget) brand.amber else brand.cyan,
                                )
                                Text(
                                    text = "${tx.amountLabel} • Fee ${tx.txnFeeEth}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "To: ${tx.toAddressOrLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = tx.txHash,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(
                                        onClick = { onCopyIdentifier("BaseScan TxHash", tx.txHash) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy transaction hash",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onOpenUrl(tx.baseScanTxUrl) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Open transaction on BaseScan",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (filteredTxs.size > 4) {
                OutlinedButton(
                    onClick = onToggleShowAll,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_all_basescan_txs"),
                ) {
                    Icon(
                        imageVector = if (showAllTxs) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showAllTxs) "Show Fewer Transactions" else "Show All ${filteredTxs.size} Transactions",
                    )
                }
            }
        }
    }
}

@Composable
private fun EthPriceTrackerCard(
    priceState: EthPriceTrackerUiState,
    alerts: List<EthPriceAlert>,
    onFetchPrice: () -> Unit,
    onToggleAutoTrack: (Boolean) -> Unit,
    onUpdateCustomRpcUrl: (String) -> Unit,
    onAddAlert: (String, String) -> Unit,
    onToggleAlert: (String, Boolean) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onDismissBanner: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    var selectedDirection by remember { mutableStateOf("ABOVE") }
    var thresholdInput by remember { mutableStateOf("") }
    var showRpcSettings by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        // In-app banner and snackbar notifications always fire even if system notifications are declined
    }

    val ensureNotificationPermissionIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (priceState.activeAlertBanner != null) brand.amber.copy(alpha = 0.75f) else brand.emerald.copy(alpha = 0.45f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("eth_price_tracker_card"),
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
                            imageVector = Icons.AutoMirrored.Filled.ShowChart,
                            contentDescription = "ETH/USD Base RPC Price Tracker",
                            tint = brand.emerald,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "COINBASE CLOUD / BASE RPC • ORACLE",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                        )
                        Text(
                            text = "ETH/USD Price & Threshold Alerts",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                IconButton(
                    onClick = { showRpcSettings = !showRpcSettings },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("custom_rpc_toggle_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Configure Coinbase Cloud / Base RPC URL",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!priceState.activeAlertBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = brand.amberContainer,
                    border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("eth_price_alert_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "ETH Price Alert Triggered",
                            tint = brand.amber,
                        )
                        Text(
                            text = priceState.activeAlertBanner,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissBanner,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss ETH price alert",
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = priceState.sourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                        )
                        val priceLabel = priceState.currentPriceUsd?.let {
                            String.format(Locale.US, "$%,.2f", it)
                        } ?: "Tap Fetch Price"
                        Text(
                            text = priceLabel,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val meta = buildString {
                            if (priceState.lastUpdatedUtc != null) {
                                append("Updated ${priceState.lastUpdatedUtc}")
                            } else {
                                append("Chainlink feed 0x7104...Bb70 on Base")
                            }
                            if (!priceState.roundId.isNullOrBlank()) {
                                append(" • Round ${priceState.roundId}")
                            }
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    FilledTonalButton(
                        onClick = onFetchPrice,
                        enabled = !priceState.isLoading,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fetch_eth_price_button"),
                    ) {
                        if (priceState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Fetch live ETH/USD price",
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Fetch Price", maxLines = 1)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Poll Every 15s",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (priceState.isAutoTracking) "Monitoring Base RPC oracle live" else "Manual refresh or toggle to auto-monitor",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = priceState.isAutoTracking,
                    onCheckedChange = { enabled ->
                        if (enabled) ensureNotificationPermissionIfNeeded()
                        onToggleAutoTrack(enabled)
                    },
                    modifier = Modifier.testTag("auto_track_price_switch"),
                )
            }

            AnimatedVisibility(visible = showRpcSettings) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = priceState.customRpcUrl,
                        onValueChange = onUpdateCustomRpcUrl,
                        label = { Text("Custom Coinbase Cloud / Base RPC URL (optional)") },
                        placeholder = { Text(HttpBaseRpcClient.BASE_MAINNET_RPC_URL) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_rpc_url_input"),
                    )
                    Text(
                        text = "Leave blank to query ${HttpBaseRpcClient.BASE_MAINNET_RPC_URL} (with Coinbase Spot fallback).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!priceState.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = priceState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            HorizontalDivider(color = brand.cardBorder)

            Text(
                text = "Custom Price Threshold Alert",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = selectedDirection == "ABOVE",
                    onClick = { selectedDirection = "ABOVE" },
                    label = { Text("Above (≥)") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("threshold_direction_ABOVE"),
                )
                FilterChip(
                    selected = selectedDirection == "BELOW",
                    onClick = { selectedDirection = "BELOW" },
                    label = { Text("Below (≤)") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("threshold_direction_BELOW"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = thresholdInput,
                    onValueChange = { thresholdInput = it },
                    label = { Text("Target USD (e.g. 2500)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("threshold_usd_input"),
                )
                Button(
                    onClick = {
                        onAddAlert(selectedDirection, thresholdInput)
                        thresholdInput = ""
                        ensureNotificationPermissionIfNeeded()
                    },
                    enabled = thresholdInput.isNotBlank(),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("save_threshold_button"),
                ) {
                    Text("Set Alert", maxLines = 1)
                }
            }

            if (alerts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    alerts.forEach { alert ->
                        val triggered = alert.lastTriggeredAtUtc != null
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (triggered) brand.amberContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (triggered) brand.amber.copy(alpha = 0.6f) else brand.cardBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("eth_alert_row_${alert.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val dirSymbol = if (alert.direction == "ABOVE") "≥" else "≤"
                                    val targetFormatted = String.format(Locale.US, "$%,.2f", alert.thresholdUsd)
                                    Text(
                                        text = "${alert.direction} $dirSymbol $targetFormatted",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (triggered) brand.amber else MaterialTheme.colorScheme.onSurface,
                                    )
                                    val statusText = if (alert.lastTriggeredAtUtc != null && alert.lastTriggeredPriceUsd != null) {
                                        val trigFormatted = String.format(Locale.US, "$%,.2f", alert.lastTriggeredPriceUsd)
                                        "Crossed at $trigFormatted • ${alert.lastTriggeredAtUtc}"
                                    } else if (alert.isEnabled) {
                                        "Armed • Monitoring crossings"
                                    } else {
                                        "Paused"
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = alert.isEnabled,
                                        onCheckedChange = { enabled -> onToggleAlert(alert.id, enabled) },
                                        modifier = Modifier.testTag("toggle_alert_${alert.id}"),
                                    )
                                    IconButton(
                                        onClick = { onDeleteAlert(alert.id) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("delete_alert_${alert.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete price alert",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}




