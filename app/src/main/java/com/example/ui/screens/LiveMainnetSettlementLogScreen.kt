package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.analytics.LiveMainnetSettlementEngine
import com.example.analytics.LiveMainnetSettlementRecord
import com.example.analytics.MainnetRailType
import com.example.analytics.SettlementStatus
import com.example.ui.components.AnimatedAssetStatusBadge
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMainnetSettlementLogScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialRecords: List<LiveMainnetSettlementRecord> = LiveMainnetSettlementEngine.defaultSettlementRecords(),
) {
    val brand = LocalAnikaBrandColors.current
    var records by remember { mutableStateOf(initialRecords) }
    var selectedFilterRail by remember { mutableStateOf<MainnetRailType?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var inspectedRecord by remember { mutableStateOf<LiveMainnetSettlementRecord?>(null) }

    val filteredRecords = remember(records, selectedFilterRail, searchQuery) {
        records.filter { r ->
            val matchesRail = selectedFilterRail == null || r.rail == selectedFilterRail
            val matchesQuery = searchQuery.isBlank() ||
                r.title.contains(searchQuery, ignoreCase = true) ||
                r.counterpartyName.contains(searchQuery, ignoreCase = true) ||
                r.transactionHash.contains(searchQuery, ignoreCase = true) ||
                r.receiptHash.contains(searchQuery, ignoreCase = true)
            matchesRail && matchesQuery
        }
    }

    val metrics = remember(records) {
        LiveMainnetSettlementEngine.computeMetrics(records)
    }

    Scaffold(
        modifier = modifier.testTag("live_mainnet_settlement_log_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Mainnet Settlement & Payout Log",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Base Mainnet 8453 • Verified Receipts & Gas Feeds",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settlement_log_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            records = LiveMainnetSettlementEngine.defaultSettlementRecords()
                        },
                        modifier = Modifier.testTag("settlement_log_refresh_button"),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Settled Records")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .testTag("settlement_log_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Metrics Summary Hero Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settlement_metrics_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ),
                    shape = RoundedCornerShape(16.dp),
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
                            Text(
                                text = "Settlement & Payout Telemetry",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            AnimatedAssetStatusBadge(
                                label = "${metrics.verifiedReceiptCount} Verified Receipts",
                                accentColor = brand.emerald,
                                containerColor = brand.emeraldContainer,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SettlementStatBox(
                                label = "Total Volume",
                                value = "\$${String.format(Locale.US, "%,.1f", metrics.totalVolumeUsd / 1_000.0)}K",
                                modifier = Modifier.weight(1f),
                            )
                            SettlementStatBox(
                                label = "Gas Fees Paid",
                                value = "\$${String.format(Locale.US, "%.2f", metrics.totalGasFeesUsd)}",
                                modifier = Modifier.weight(1f),
                            )
                            SettlementStatBox(
                                label = "Avg Gas Gwei",
                                value = String.format(Locale.US, "%.4f", metrics.averageGasGwei),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Filters & Search Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settlement_search_input"),
                        placeholder = { Text("Search by title, counterparty, or hash...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear Search")
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedFilterRail == null,
                            onClick = { selectedFilterRail = null },
                            label = { Text("All Rails (${records.size})") },
                            modifier = Modifier.testTag("rail_chip_all"),
                        )
                        MainnetRailType.entries.forEach { rail ->
                            val count = records.count { it.rail == rail }
                            FilterChip(
                                selected = selectedFilterRail == rail,
                                onClick = { selectedFilterRail = rail },
                                label = { Text("${rail.label.substringBefore(" ")} ($count)") },
                                modifier = Modifier.testTag("rail_chip_${rail.name}"),
                            )
                        }
                    }
                }
            }

            // Settlement Records Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Mainnet Execution Log (${filteredRecords.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    AnimatedAssetStatusBadge(
                        label = "LIVE RPC SYNC",
                        accentColor = brand.cyan,
                        containerColor = brand.cyanContainer,
                    )
                }
            }

            // Record Items
            items(filteredRecords, key = { it.settlementId }) { record ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settlement_item_${record.settlementId}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    onClick = { inspectedRecord = record },
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = record.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${record.counterpartyName} • ${record.timestampUtc.take(10)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            val accent = when (record.status) {
                                SettlementStatus.VERIFIED_RECEIPT -> brand.emerald
                                SettlementStatus.SETTLED -> brand.cyan
                                SettlementStatus.CONFIRMED -> brand.violet
                                SettlementStatus.PENDING -> brand.amber
                            }
                            val container = when (record.status) {
                                SettlementStatus.VERIFIED_RECEIPT -> brand.emeraldContainer
                                SettlementStatus.SETTLED -> brand.cyanContainer
                                SettlementStatus.CONFIRMED -> brand.violetContainer
                                SettlementStatus.PENDING -> brand.amberContainer
                            }
                            AnimatedAssetStatusBadge(
                                label = record.status.label,
                                accentColor = accent,
                                containerColor = container,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "\$${"%,.2f".format(record.amountUsd)} USD (${String.format(Locale.US, "%,.2f", record.amountToken)} ${record.tokenSymbol})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Gas: \$${String.format(Locale.US, "%.2f", record.gasFeeUsd)} (${record.gasFeeGwei} Gwei)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Tx: ${record.transactionHash.take(10)}...${record.transactionHash.takeLast(6)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Rcpt: ${record.receiptHash}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Inspection Modal Dialog for Cryptographically Verified Receipt & Hash Details
    val currentInspected = inspectedRecord
    if (currentInspected != null) {
        AlertDialog(
            onDismissRequest = { inspectedRecord = null },
            icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = brand.cyan) },
            title = {
                Text(
                    text = "Mainnet Receipt & Settlement Proof",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DetailRow("Action", currentInspected.title)
                    DetailRow("Counterparty", currentInspected.counterpartyName)
                    DetailRow("Execution Rail", currentInspected.rail.label)
                    DetailRow("Amount", "\$${"%,.2f".format(currentInspected.amountUsd)} (${currentInspected.amountToken} ${currentInspected.tokenSymbol})")
                    DetailRow("Block Number", "#${currentInspected.blockNumber}")
                    DetailRow("Gas Fee", "\$${currentInspected.gasFeeUsd} (${currentInspected.gasFeeGwei} Gwei)")
                    DetailRow("Timestamp", currentInspected.timestampUtc)
                    Divider(Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Full Settlement Hash:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = currentInspected.transactionHash,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = brand.cyan,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Cryptographic Receipt Proof:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = currentInspected.receiptHash,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = brand.emerald,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { inspectedRecord = null },
                    modifier = Modifier.testTag("close_receipt_dialog_button"),
                ) {
                    Text("Close Verification")
                }
            },
        )
    }
}

@Composable
private fun SettlementStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
        )
    }
}
