package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.*
import com.example.ui.AnikaViewModel
import com.example.ui.components.AnimatedAssetStatusBadge
import com.example.ui.components.RegisterUniversalAssetDialog
import com.example.ui.components.UniversalAssetReceiptDialog
import com.example.ui.components.UniversalAssetTransferDialog
import com.example.ui.theme.LocalAnikaBrandColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalAssetCenterScreen(
    viewModel: AnikaViewModel,
    onNavigateBack: () -> Unit,
    onOpenTokenAnalytics: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.universalAssetCenterState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.testTag("universal_asset_center_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Universal Asset Center",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Section 52 • Cross-Ecosystem Mobility & Transfer Network",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("uam_nav_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenTokenAnalytics,
                        modifier = Modifier.testTag("uam_token_analytics_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = "Base IP Token Analytics",
                        )
                    }
                    IconButton(
                        onClick = { viewModel.refreshUniversalInventory() },
                        modifier = Modifier.testTag("uam_refresh_inventory_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Sync Inventory",
                        )
                    }
                    IconButton(
                        onClick = { viewModel.reconcileAllTransfers() },
                        modifier = Modifier.testTag("uam_reconcile_transfers_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FactCheck,
                            contentDescription = "Reconcile Transfers",
                        )
                    }
                    IconButton(
                        onClick = { viewModel.openRegisterAssetDialog() },
                        modifier = Modifier.testTag("uam_register_asset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = "Register Asset",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            // Banner / Notifications
            state.bannerMessage?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { viewModel.dismissUniversalAssetBanner() },
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            state.errorMessage?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { viewModel.dismissUniversalAssetBanner() },
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }

            // Metric KPI Cards Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricChip("Total Assets", "${state.kpiSummary.totalAssetsCount}")
                MetricChip("Available", "${state.kpiSummary.availableAssetsCount}")
                MetricChip("Transfer-Ready", "${state.kpiSummary.transferReadyCount}")
                MetricChip("Pending", "${state.kpiSummary.pendingTransfersCount}")
                MetricChip("Valuation", "$${"%,.0f".format(state.kpiSummary.totalDeclaredValuationUsd)}")
                MetricChip("Receipts", "${state.kpiSummary.verifiedReceiptsCount}")
            }

            // Search Bar
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.setUniversalAssetSearch(it) },
                placeholder = { Text("Search by name, ID, type, origin, or owner…") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (state.searchQuery.isNotBlank()) {
                        IconButton(onClick = { viewModel.setUniversalAssetSearch("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("uam_search_input"),
                singleLine = true,
            )

            // 13 Navigation Tabs
            ScrollableTabRow(
                selectedTabIndex = state.selectedTab.ordinal,
                modifier = Modifier.fillMaxWidth(),
                edgePadding = 16.dp,
            ) {
                UniversalAssetCenterTab.entries.forEach { tab ->
                    Tab(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectUniversalAssetTab(tab) },
                        text = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("uam_tab_${tab.name.lowercase()}"),
                    )
                }
            }

            // Main Content Area
            if (state.selectedTab == UniversalAssetCenterTab.TRANSFER_HISTORY) {
                TransferHistoryList(
                    transfers = state.transfers,
                    onViewReceipt = { transfer ->
                        val receipt = state.receipts.firstOrNull { it.transferId == transfer.transferId }
                        viewModel.selectReceiptDetail(receipt)
                    },
                    onRecover = { transfer ->
                        viewModel.recoverFailedTransfer(transfer.transferId)
                    },
                )
            } else {
                val assetList = state.filteredAssets
                if (assetList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "No assets found in ${state.selectedTab.label}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(assetList, key = { it.universalAssetId }) { asset ->
                            UniversalAssetCard(
                                asset = asset,
                                onTransferClick = { viewModel.openTransferDialog(asset) },
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Dialogs
    if (state.isTransferDialogVisible) {
        UniversalAssetTransferDialog(
            state = state,
            viewModel = viewModel,
        )
    }

    if (state.selectedReceiptDetail != null) {
        UniversalAssetReceiptDialog(
            receipt = state.selectedReceiptDetail,
            onDismiss = { viewModel.selectReceiptDetail(null) },
        )
    }

    if (state.isRegisterAssetDialogVisible) {
        RegisterUniversalAssetDialog(
            state = state,
            viewModel = viewModel,
        )
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun UniversalAssetCard(
    asset: UniversalAssetRecordEntity,
    onTransferClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("uam_asset_card_${asset.universalAssetId}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.assetName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${asset.universalAssetId} • ${asset.originApplication}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                val brand = LocalAnikaBrandColors.current
                val isAvailable = asset.currentTransferStatus == AssetAvailabilityStatus.AVAILABLE.name ||
                    asset.currentTransferStatus == AssetAvailabilityStatus.TRANSFER_READY.name

                AnimatedAssetStatusBadge(
                    label = asset.currentTransferStatus,
                    accentColor = if (isAvailable) brand.emerald else brand.cyan,
                    containerColor = if (isAvailable) brand.emeraldContainer else brand.cyanContainer,
                    modifier = Modifier.testTag("uam_badge_${asset.universalAssetId}"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Valuation: $${"%,.2f".format(asset.ownerDeclaredValuationUsd)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Custody: ${asset.currentCustodyLocation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Classification: ${asset.transferabilityClassification}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    onClick = onTransferClick,
                    modifier = Modifier.testTag("uam_btn_transfer_${asset.universalAssetId}"),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Transfer")
                }
            }
        }
    }
}

@Composable
private fun TransferHistoryList(
    transfers: List<UniversalAssetTransferRecordEntity>,
    onViewReceipt: (UniversalAssetTransferRecordEntity) -> Unit,
    onRecover: (UniversalAssetTransferRecordEntity) -> Unit,
) {
    if (transfers.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("No transfers recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(transfers, key = { it.transferId }) { tr ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("uam_transfer_item_${tr.transferId}"),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = tr.assetName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = if (tr.transferStatus == AssetTransferStatus.COMPLETED.name) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                },
                            ) {
                                Text(
                                    text = tr.transferStatus,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "${tr.movementCategory} • ${tr.sourceCustody} -> ${tr.targetCustody}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = "Ref: ${tr.txHashOrReceiptRef}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (tr.transferStatus == AssetTransferStatus.FAILED_RECOVERABLE.name) {
                                OutlinedButton(
                                    onClick = { onRecover(tr) },
                                    modifier = Modifier.testTag("uam_recover_btn_${tr.transferId}"),
                                ) {
                                    Text("Recover")
                                }
                                Spacer(Modifier.width(8.dp))
                            }
                            TextButton(
                                onClick = { onViewReceipt(tr) },
                                modifier = Modifier.testTag("uam_receipt_btn_${tr.transferId}"),
                            ) {
                                Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Receipt")
                            }
                        }
                    }
                }
            }
        }
    }
}
