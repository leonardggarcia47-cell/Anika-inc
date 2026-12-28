package com.example.casino

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.export.RoyaltyProfitExportCard
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

@Composable
fun CasinoRecordsAndExportSection(
    viewModel: CasinoViewModel,
    state: CasinoState,
) {
    val brand = LocalAnikaBrandColors.current
    var showAddForm by remember { mutableStateOf(false) }
    var partnerInput by remember { mutableStateOf("") }
    var assetInput by remember { mutableStateOf("") }
    var grossInput by remember { mutableStateOf("") }
    var rateInput by remember { mutableStateOf("18.5") }
    var notesInput by remember { mutableStateOf("") }

    val exportPayload = remember(
        state.chipBalance,
        state.totalWon,
        state.totalLost,
        state.biggestWin,
        state.gamesPlayed,
        state.profitLogs,
        state.royaltyLogs,
    ) {
        viewModel.buildExportPayload(state)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("casino_records_export_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Downloadable Export Card (CSV / TXT Summary / JSON)
        RoyaltyProfitExportCard(
            payload = exportPayload,
            filePrefix = "anika_royalty_profit_summary",
            testTagPrefix = "casino_export",
            onStatusMessage = { msg -> viewModel.setStatusMessage(msg) },
        )

        // 2. Incoming Royalty Split Log Manager
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = "Incoming Royalty Split Logs",
                            tint = brand.cyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "Incoming Royalty Split Logs (${state.royaltyLogs.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Paid by partners to creator • 0.0% paid out by creator",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showAddForm = !showAddForm },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_add_royalty_log_btn"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (showAddForm) "Close" else "Add Log")
                    }
                }

                AnimatedVisibility(visible = showAddForm) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        OutlinedTextField(
                            value = partnerInput,
                            onValueChange = { partnerInput = it },
                            label = { Text("Partner / Licensee Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("royalty_log_partner_input"),
                        )
                        OutlinedTextField(
                            value = assetInput,
                            onValueChange = { assetInput = it },
                            label = { Text("Asset / Scope (optional)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("royalty_log_asset_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = grossInput,
                                onValueChange = { grossInput = it },
                                label = { Text("Gross Base ($)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("royalty_log_gross_input"),
                            )
                            OutlinedTextField(
                                value = rateInput,
                                onValueChange = { rateInput = it },
                                label = { Text("Rate (%)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("royalty_log_rate_input"),
                            )
                        }
                        OutlinedTextField(
                            value = notesInput,
                            onValueChange = { notesInput = it },
                            label = { Text("Notes (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                val added = viewModel.addRoyaltySplitLog(
                                    partnerName = partnerInput,
                                    assetOrScope = assetInput,
                                    grossBaseUsd = grossInput.toDoubleOrNull() ?: 0.0,
                                    royaltyRatePercent = rateInput.toDoubleOrNull() ?: 0.0,
                                    notes = notesInput,
                                )
                                if (added) {
                                    partnerInput = ""
                                    assetInput = ""
                                    grossInput = ""
                                    notesInput = ""
                                    showAddForm = false
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("save_royalty_log_btn"),
                        ) {
                            Text("Save Incoming Royalty Log", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (state.royaltyLogs.isEmpty()) {
                    Text(
                        text = "No royalty split entries logged yet. Tap 'Add Log' to record an agreement split for your downloadable summary.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.royaltyLogs.take(10).forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.partnerName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "%s • Base $%,.2f @ %.1f%% • Paid Out: $0.00",
                                            entry.assetOrScope,
                                            entry.grossBaseUsd,
                                            entry.royaltyRatePercent,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = String.format(Locale.US, "+$%,.2f", entry.incomingRoyaltyUsd),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                    ),
                                    color = brand.emerald,
                                )
                                IconButton(
                                    onClick = { viewModel.removeRoyaltySplitLog(entry.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove royalty split entry",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Recent Profit & Round Records Log
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = "Profit and Round Log",
                            tint = brand.amber,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Profit & Round Records (${state.profitLogs.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (state.profitLogs.isNotEmpty() || state.royaltyLogs.isNotEmpty()) {
                        TextButton(
                            onClick = { viewModel.clearExportLogs() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_export_logs_btn"),
                        ) {
                            Text("Clear Logs")
                        }
                    }
                }

                if (state.profitLogs.isEmpty()) {
                    Text(
                        text = "Play any game round to automatically log bets, returns, and net chip profit here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.profitLogs.take(12).forEach { record ->
                        val sign = if (record.netProfit > 0.0) "+" else ""
                        val netColor = when {
                            record.netProfit > 0.0 -> brand.emerald
                            record.netProfit < 0.0 -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${record.source} • ${record.status}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${record.notes} (${record.timestampUtc.take(19).replace('T', ' ')})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = String.format(Locale.US, "%s%.0f", sign, record.netProfit),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                    ),
                                    color = netColor,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
