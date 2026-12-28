package com.example.ledger

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.material3.Badge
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.export.RoyaltyProfitExportPayload
import com.example.tokenization.TokenizedAssetDraft
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.web3.IpCollateralWalletRecord
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AiStudioIpLedgerScreen(
    viewModel: AiStudioIpLedgerViewModel,
    tokenDrafts: List<TokenizedAssetDraft>,
    collateralRecords: List<IpCollateralWalletRecord>,
    baseExportPayload: RoyaltyProfitExportPayload? = null,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val brand = LocalAnikaBrandColors.current
    val usd = remember { NumberFormat.getCurrencyInstance(Locale.US) }

    BackHandler(onBack = onBack)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ip_ledger_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("ip_ledger_back_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = brand.emerald,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "AI Studio IP Ledger",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "IP Values • Incoming Royalties • Payouts • SHA-256 Chain",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.emerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Badge(
                            containerColor = if (state.chainIntegrityValid) brand.emeraldContainer else MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("ip_ledger_chain_badge"),
                        ) {
                            Text(
                                text = if (state.chainIntegrityValid) "CHAIN OK" else "CHECK",
                                color = if (state.chainIntegrityValid) brand.emerald else MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    ScrollableTabRow(
                        selectedTabIndex = state.activeTab.ordinal,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        edgePadding = 12.dp,
                    ) {
                        IpLedgerTab.entries.forEach { tab ->
                            Tab(
                                selected = state.activeTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                text = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag("ip_ledger_tab_${tab.name}"),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .testTag("ip_ledger_list"),
            ) {
                item(key = "ledger_status_banner") {
                    val isErr = !state.errorMessage.isNullOrBlank()
                    Surface(
                        color = if (isErr) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (isErr) MaterialTheme.colorScheme.error else brand.emerald.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isErr) state.errorMessage.orEmpty() else state.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isErr) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (isErr) {
                                IconButton(onClick = { viewModel.clearError() }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Dismiss error")
                                }
                            }
                        }
                    }
                }

                item(key = "ledger_kpi_strip") {
                    LedgerKpiSummaryGrid(snapshot = state.snapshot, usd = usd)
                }

                when (state.activeTab) {
                    IpLedgerTab.REGISTER -> {
                        item(key = "sync_actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { viewModel.syncFromWorkspace(tokenDrafts, collateralRecords) },
                                    colors = ButtonDefaults.buttonColors(containerColor = brand.cyan, contentColor = brand.onCyan),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("ip_ledger_sync_btn"),
                                ) {
                                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sync Workspace IP", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.verifyIntegrity() },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ip_ledger_verify_chain_btn"),
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Verify")
                                }
                            }
                        }

                        item(key = "add_ip_form") {
                            AddAiStudioIpCard(
                                onAdd = { title, desc, origin, ref, std, method, valueUsd, royaltyPct, copyright ->
                                    viewModel.addIpEntry(
                                        title = title,
                                        description = desc,
                                        origin = origin,
                                        contractOrRef = ref,
                                        tokenStandard = std,
                                        valuationMethod = method,
                                        estimatedValueUsd = valueUsd,
                                        incomingRoyaltyPercent = royaltyPct,
                                        copyrightStatus = copyright,
                                    )
                                },
                            )
                        }

                        items(state.snapshot.entries, key = { it.id }) { entry ->
                            IpLedgerEntryCard(
                                entry = entry,
                                pendingInUsd = state.snapshot.incomingAccruedFor(entry.id),
                                receivedInUsd = state.snapshot.incomingReceivedFor(entry.id),
                                creatorPaidOutUsd = state.snapshot.creatorPaidOutFor(entry.id),
                                usd = usd,
                                onOpenValuations = { viewModel.selectTab(IpLedgerTab.VALUATIONS) },
                                onOpenPayouts = { viewModel.selectTab(IpLedgerTab.PAYOUTS) },
                                onRemove = { viewModel.removeEntry(entry.id) },
                            )
                        }
                    }

                    IpLedgerTab.VALUATIONS -> {
                        item(key = "valuations_tab_content") {
                            IpLedgerValuationsTab(
                                snapshot = state.snapshot,
                                onUpdateOwnerValuation = { id, valUsd, method, royPct ->
                                    viewModel.updateEntryValuation(id, valUsd, method, royPct)
                                },
                                onApplyReliefFromRoyalty = { id, rev, roy, disc, years ->
                                    viewModel.applyReliefFromRoyaltyValuation(id, rev, roy, disc, years)
                                },
                            )
                        }
                    }

                    IpLedgerTab.PAYOUTS -> {
                        item(key = "payouts_tab_content") {
                            IpLedgerPayoutsTab(
                                snapshot = state.snapshot,
                                onRecordEvent = { entryId, counterparty, type, gross, rate, explicit, rail, ref, status, notes ->
                                    viewModel.recordRoyaltyOrPayoutEvent(
                                        entryId = entryId,
                                        counterparty = counterparty,
                                        eventType = type,
                                        grossBaseUsd = gross,
                                        royaltyRatePercent = rate,
                                        explicitAmountUsd = explicit,
                                        settlementRail = rail,
                                        txOrInvoiceRef = ref,
                                        status = status,
                                        notes = notes,
                                    )
                                },
                            )
                        }
                    }

                    IpLedgerTab.EXPORT -> {
                        item(key = "export_tab_content") {
                            val exportPayload = remember(state.snapshot, baseExportPayload) {
                                viewModel.buildExportPayload(baseExportPayload)
                            }
                            IpLedgerExportTab(
                                payload = exportPayload,
                                chainIntegrityValid = state.chainIntegrityValid,
                                eventCount = state.snapshot.events.size,
                                onStatusMessage = { viewModel.setStatusMessage(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerKpiSummaryGrid(
    snapshot: AiStudioIpLedgerSnapshot,
    usd: NumberFormat,
) {
    val brand = LocalAnikaBrandColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiBox(
                label = "Total IP Value",
                value = usd.format(snapshot.totalValuationUsd),
                sub = "${snapshot.valuedAssetsCount}/${snapshot.entries.size} valued • 50% base ${usd.format(snapshot.totalBorrowingBaseUsd)}",
                accent = brand.cyan,
                modifier = Modifier.weight(1f).testTag("ip_ledger_kpi_value"),
            )
            KpiBox(
                label = "Royalties Accrued",
                value = usd.format(snapshot.totalPendingPartnerPayoutsUsd),
                sub = "Received: ${usd.format(snapshot.totalIncomingRoyaltiesReceivedUsd)}",
                accent = brand.emerald,
                modifier = Modifier.weight(1f).testTag("ip_ledger_kpi_royalties"),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiBox(
                label = "Creator Paid Out",
                value = usd.format(snapshot.totalCreatorPaidOutUsd),
                sub = "Default 0.0% payout rule",
                accent = brand.amber,
                modifier = Modifier.weight(1f).testTag("ip_ledger_kpi_creator_out"),
            )
            KpiBox(
                label = "Audit Events",
                value = "${snapshot.events.size} logged",
                sub = "Net pos: ${usd.format(snapshot.netCreatorRoyaltyPositionUsd)}",
                accent = brand.violet,
                modifier = Modifier.weight(1f).testTag("ip_ledger_kpi_events"),
            )
        }
    }
}

@Composable
private fun KpiBox(
    label: String,
    value: String,
    sub: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AddAiStudioIpCard(
    onAdd: (
        title: String,
        description: String,
        origin: IpAssetOrigin,
        contractOrRef: String,
        tokenStandard: String,
        method: IpValuationMethod,
        valueUsd: Double,
        royaltyPct: Double,
        copyrightStatus: String,
    ) -> Boolean,
) {
    val brand = LocalAnikaBrandColors.current
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var origin by rememberSaveable { mutableStateOf(IpAssetOrigin.AI_STUDIO_APP) }
    var contractOrRef by rememberSaveable { mutableStateOf("") }
    var tokenStandard by rememberSaveable { mutableStateOf("OFF-CHAIN DEED") }
    var method by rememberSaveable { mutableStateOf(IpValuationMethod.OWNER_DECLARED) }
    var valueText by rememberSaveable { mutableStateOf("0") }
    var royaltyText by rememberSaveable { mutableStateOf("10.0") }
    var copyrightStatus by rememberSaveable { mutableStateOf("Hybrid AI-Assisted / Trade Secret") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AddCircleOutline, contentDescription = null, tint = brand.emerald)
                Text("Register New AI Studio IP", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("IP Asset Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("ip_ledger_add_title_input"),
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Function / Description") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IpAssetOrigin.entries.forEach { o ->
                    FilterChip(
                        selected = origin == o,
                        onClick = { origin = o },
                        label = { Text(o.label) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text("Value USD (0=unappraised)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.2f).testTag("ip_ledger_add_value_input"),
                )
                OutlinedTextField(
                    value = royaltyText,
                    onValueChange = { royaltyText = it },
                    label = { Text("Incoming Roy %") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f).testTag("ip_ledger_add_royalty_input"),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = contractOrRef,
                    onValueChange = { contractOrRef = it },
                    label = { Text("Contract / Docket Ref") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.weight(1.4f),
                )
                OutlinedTextField(
                    value = tokenStandard,
                    onValueChange = { tokenStandard = it },
                    label = { Text("Standard") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = copyrightStatus,
                onValueChange = { copyrightStatus = it },
                label = { Text("IP Protection Status") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IpValuationMethod.entries.forEach { m ->
                    FilterChip(
                        selected = method == m,
                        onClick = { method = m },
                        label = { Text(m.label) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }
            Button(
                onClick = {
                    val ok = onAdd(
                        title,
                        description,
                        origin,
                        contractOrRef,
                        tokenStandard,
                        method,
                        valueText.replace(",", "").toDoubleOrNull() ?: 0.0,
                        royaltyText.toDoubleOrNull() ?: 10.0,
                        copyrightStatus,
                    )
                    if (ok) {
                        title = ""
                        description = ""
                        contractOrRef = ""
                        valueText = "0"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = brand.emerald, contentColor = brand.onEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ip_ledger_add_btn"),
            ) {
                Text("Add IP to Ledger (0% Creator Payout)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun IpLedgerEntryCard(
    entry: AiStudioIpLedgerEntry,
    pendingInUsd: Double,
    receivedInUsd: Double,
    creatorPaidOutUsd: Double,
    usd: NumberFormat,
    onOpenValuations: () -> Unit,
    onOpenPayouts: () -> Unit,
    onRemove: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ip_ledger_entry_${entry.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "${entry.id} • ${entry.origin.label} • ${entry.tokenStandard}",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                }
                Badge(
                    containerColor = if (entry.isValued) brand.emeraldContainer else brand.amberContainer,
                ) {
                    Text(
                        text = if (entry.isValued) usd.format(entry.estimatedValueUsd) else "UNAPPRAISED",
                        color = if (entry.isValued) brand.emerald else brand.amber,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(entry.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Royalty In: ${String.format(Locale.US, "%.2f", entry.incomingRoyaltyRatePercent)}% • Accrued: ${usd.format(pendingInUsd)} • Received: ${usd.format(receivedInUsd)} • Creator Paid: ${usd.format(creatorPaidOutUsd)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val context = LocalContext.current
            val clipboardManager = LocalClipboardManager.current
            val isContract = entry.contractOrRef.startsWith("0x") && entry.contractOrRef.length == 42

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${entry.copyrightStatus} • ${entry.contractOrRef.ifBlank { "Local" }}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isContract) {
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(entry.contractOrRef))
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Contract Address",
                            tint = brand.cyan,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://basescan.org/address/${entry.contractOrRef}")).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open Contract on Basescan",
                            tint = brand.emerald,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenValuations, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Value")
                }
                OutlinedButton(onClick = onOpenPayouts, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Log Payout")
                }
                OutlinedButton(onClick = onRemove, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove IP entry", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
