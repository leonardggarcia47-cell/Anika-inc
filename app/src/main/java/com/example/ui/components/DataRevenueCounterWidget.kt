package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.DataRevenueDisclosure
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.DataRevenueEngine
import com.example.wallet.DataRevenueWalletUiState
import java.util.Locale

@Composable
fun DataRevenueCounterWidget(
    state: DataRevenueWalletUiState,
    onRefreshTelemetry: () -> Unit,
    onRecordManualDisclosure: (
        recipient: String,
        dataMb: Double,
        grossPaidUsd: Double,
        dataCategory: String,
        txReference: String,
    ) -> Unit,
    onImportJsonDisclosure: (String) -> Unit,
    onSavePartnerFeedUrl: (String) -> Unit,
    onSyncPartnerFeed: () -> Unit,
    onDeleteDisclosure: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var showRecordDialog by remember { mutableStateOf(false) }
    var showFeedUrlDialog by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("data_revenue_widget_card"),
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
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = "Data-to-Revenue Royalty Wallet",
                            tint = brand.emerald,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "DATA-TO-REVENUE COUNTER & WALLET",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                        )
                        Text(
                            text = "Partnership Royalty Split Ledger",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                IconButton(
                    onClick = onRefreshTelemetry,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("data_revenue_refresh_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh device TrafficStats counter",
                        tint = brand.cyan,
                    )
                }
            }

            // Wallet Totals & Counter Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricTile(
                    label = "User Share Wallet",
                    value = String.format(Locale.US, "$%,.2f", state.totalUserShareUsd),
                    subtext = String.format(Locale.US, "%.1f%% Royalty", state.activeRoyaltyPercent),
                    accent = brand.emerald,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("data_revenue_wallet_balance"),
                )
                MetricTile(
                    label = "Data Disclosed",
                    value = String.format(Locale.US, "%.2f MB", state.totalDisclosedDataMb),
                    subtext = "${state.transactionCount} verified tx",
                    accent = brand.cyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("data_revenue_total_mb"),
                )
                MetricTile(
                    label = "Gross Paid",
                    value = String.format(Locale.US, "$%,.2f", state.totalGrossPaidUsd),
                    subtext = "Partner gross",
                    accent = brand.amber,
                    modifier = Modifier.weight(1f),
                )
            }

            // Active Partnership Split & Destination Wallet Strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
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
                            text = state.activePartnerName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = state.activeAgreementStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.activeAgreementStatus == "SELF_ATTESTED_EIP191") {
                                brand.emerald
                            } else {
                                brand.amber
                            },
                        )
                    }
                    Text(
                        text = "Payout Wallet: ${state.walletAddress} • Rail: ${state.settlementRail}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (state.trafficSnapshot.telemetryAvailable) {
                            String.format(
                                Locale.US,
                                "Live Device TrafficStats: TX %.2f MB • RX %.2f MB (App: %.1f KB / %.1f KB)",
                                state.trafficSnapshot.deviceTotalTxMb,
                                state.trafficSnapshot.deviceTotalRxMb,
                                state.trafficSnapshot.appTxKb,
                                state.trafficSnapshot.appRxKb,
                            )
                        } else {
                            "Live Device TrafficStats: kernel counters active on physical Android hardware"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.cyan,
                    )
                }
            }

            // Honest API Transparency Banner (Zero Fake Data)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.amberContainer.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("data_revenue_transparency_notice"),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = brand.amber,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Google does not provide a public Android OS or automated API reporting device data sales, recipients, or payouts. Real TrafficStats device bytes are counted live above; credit this wallet strictly from verified partner disclosure feeds or statements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            state.lastError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onDismissError) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            // Actions: Record Verified Disclosure, Configure HTTPS Feed, Sync Feed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { showRecordDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("record_data_disclosure_btn"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log Disclosure", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = { showFeedUrlDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("configure_data_feed_btn"),
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Feed URL", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onSyncPartnerFeed,
                    enabled = state.partnerFeedUrl.isNotBlank() && !state.isSyncingFeed,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sync_data_feed_btn"),
                ) {
                    if (state.isSyncingFeed) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sync", maxLines = 1)
                }
            }

            if (state.partnerFeedUrl.isNotBlank()) {
                Text(
                    text = "Configured Feed: ${state.partnerFeedUrl}" +
                        (state.lastSyncUtc?.let { " • Synced $it" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            HorizontalDivider(color = brand.cardBorder)

            if (state.disclosures.isEmpty()) {
                Text(
                    text = "No verified partner data-sale transactions recorded yet. Pin the 'Data-to-Revenue Wallet' widget to your Android home screen or tap Log Disclosure when a partner statement or webhook event arrives.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("data_revenue_empty_state"),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.disclosures.take(5).forEach { item ->
                        DisclosureLedgerRow(
                            disclosure = item,
                            onDelete = { onDeleteDisclosure(item.id) },
                        )
                    }
                }
            }
        }
    }

    if (showRecordDialog) {
        RecordDisclosureDialog(
            royaltyPercent = state.activeRoyaltyPercent,
            onDismiss = { showRecordDialog = false },
            onSaveForm = { recipient, dataMb, grossPaidUsd, category, txRef ->
                onRecordManualDisclosure(recipient, dataMb, grossPaidUsd, category, txRef)
                showRecordDialog = false
            },
            onImportJson = { rawJson ->
                onImportJsonDisclosure(rawJson)
                showRecordDialog = false
            },
        )
    }

    if (showFeedUrlDialog) {
        PartnerFeedUrlDialog(
            currentUrl = state.partnerFeedUrl,
            onDismiss = { showFeedUrlDialog = false },
            onSave = { url ->
                onSavePartnerFeedUrl(url)
                showFeedUrlDialog = false
            },
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    subtext: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DisclosureLedgerRow(
    disclosure: DataRevenueDisclosure,
    onDelete: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("disclosure_row_${disclosure.id}"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Went To: ${disclosure.recipientEntity}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${disclosure.dataCategory} • ${disclosure.disclosureSource}",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete disclosure record",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = String.format(Locale.US, "Data: %.2f MB", disclosure.dataVolumeMb),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = String.format(Locale.US, "Paid: $%,.2f", disclosure.grossPaidUsd),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "Your Share (%.1f%%): $%,.2f",
                        disclosure.userSharePercent,
                        disclosure.userShareUsd,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = brand.emerald,
                )
            }

            Text(
                text = "Ref: ${disclosure.txReference} • ${disclosure.timestampUtc}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RecordDisclosureDialog(
    royaltyPercent: Double,
    onDismiss: () -> Unit,
    onSaveForm: (
        recipient: String,
        dataMb: Double,
        grossPaidUsd: Double,
        dataCategory: String,
        txReference: String,
    ) -> Unit,
    onImportJson: (String) -> Unit,
) {
    var useJsonMode by remember { mutableStateOf(false) }
    var recipient by remember { mutableStateOf("") }
    var dataMbText by remember { mutableStateOf("") }
    var grossPaidText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Device Telemetry & Attribution") }
    var txRef by remember { mutableStateOf("") }
    var jsonInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val previewGross = grossPaidText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val previewShare = DataRevenueEngine.computeUserShareUsd(previewGross, royaltyPercent)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("record_disclosure_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Record Partner Data Disclosure",
                    style = MaterialTheme.typography.titleLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !useJsonMode,
                        onClick = { useJsonMode = false },
                        label = { Text("Statement Entry") },
                    )
                    FilterChip(
                        selected = useJsonMode,
                        onClick = { useJsonMode = true },
                        label = { Text("Partner JSON") },
                        modifier = Modifier.testTag("disclosure_json_mode_chip"),
                    )
                }

                if (!useJsonMode) {
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        label = { Text("Recipient / Buyer Entity") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("disclosure_recipient_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dataMbText,
                            onValueChange = { dataMbText = it },
                            label = { Text("Data Sold (MB)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("disclosure_mb_input"),
                        )
                        OutlinedTextField(
                            value = grossPaidText,
                            onValueChange = { grossPaidText = it },
                            label = { Text("Gross Paid (USD)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("disclosure_gross_usd_input"),
                        )
                    }
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Data Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = txRef,
                        onValueChange = { txRef = it },
                        label = { Text("Settlement / Receipt Reference (optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("disclosure_tx_ref_input"),
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Calculated User Royalty Share (%.1f%%): $%,.2f",
                            royaltyPercent,
                            previewShare,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = LocalAnikaBrandColors.current.emerald,
                    )
                } else {
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        label = { Text("Partner JSON Payload") },
                        placeholder = {
                            Text("""{"recipient":"Partner DSP","dataMb":42.5,"grossPaidUsd":120.0,"txReference":"REV-001"}""")
                        },
                        minLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("disclosure_json_input"),
                    )
                }

                validationError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (useJsonMode) {
                                if (jsonInput.isBlank()) {
                                    validationError = "Paste a valid JSON disclosure payload."
                                } else {
                                    onImportJson(jsonInput)
                                }
                            } else {
                                val mb = dataMbText.toDoubleOrNull()
                                val usd = grossPaidText.toDoubleOrNull()
                                when {
                                    recipient.isBlank() -> validationError = "Recipient entity is required."
                                    mb == null || mb <= 0.0 -> validationError = "Enter a valid positive MB amount."
                                    usd == null || usd < 0.0 -> validationError = "Enter a valid USD amount."
                                    else -> onSaveForm(recipient, mb, usd, category, txRef)
                                }
                            }
                        },
                        modifier = Modifier.testTag("save_disclosure_btn"),
                    ) {
                        Text("Credit Royalty Wallet")
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerFeedUrlDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var urlInput by remember(currentUrl) { mutableStateOf(currentUrl) }
    var errText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Partner Disclosure Feed URL",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Configure an HTTPS webhook/JSON endpoint from your partner backend that emits verified data-sale transactions (`recipient`, `dataMb`, `grossPaidUsd`, `txReference`).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("HTTPS Feed Endpoint") },
                    placeholder = { Text("https://api.example.com/partner/disclosures") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_feed_url_input"),
                )
                errText?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val trimmed = urlInput.trim()
                            if (trimmed.isNotEmpty() && !trimmed.startsWith("https://", ignoreCase = true)) {
                                errText = "Endpoint must start with https://"
                            } else {
                                onSave(trimmed)
                            }
                        },
                        modifier = Modifier.testTag("save_partner_feed_url_btn"),
                    ) {
                        Text("Save Endpoint")
                    }
                }
            }
        }
    }
}
