package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ucc.AuditLogPillar
import com.example.ucc.AuditLogSeverity
import com.example.ucc.ConstitutionalAuditLogEngine
import com.example.ucc.ConstitutionalAuditLogEntry
import com.example.ucc.ConstitutionalAuditLogRunner
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.UccHttpTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConstitutionalAuditLogScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
    autoRunOnOpen: Boolean = true,
) {
    BackHandler { onNavigateBack() }

    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val runner = remember(transport) { ConstitutionalAuditLogRunner(transport) }

    val entries by runner.entries.collectAsState()
    val summary by runner.summary.collectAsState()

    var selectedPillar by remember { mutableStateOf(AuditLogPillar.ALL) }
    var selectedSeverity by remember { mutableStateOf(AuditLogSeverity.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var autoPollEnabled by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val filteredEntries = remember(entries, selectedPillar, selectedSeverity, searchQuery) {
        ConstitutionalAuditLogEngine.filterEntries(entries, selectedPillar, selectedSeverity, searchQuery)
    }

    val passCount = remember(entries) { entries.count { it.severity == AuditLogSeverity.PASS } }
    val watchCount = remember(entries) { entries.count { it.severity == AuditLogSeverity.WATCH } }
    val gapCount = remember(entries) { entries.count { it.severity == AuditLogSeverity.GAP } }
    val errorCount = remember(entries) { entries.count { it.severity == AuditLogSeverity.ERROR } }

    LaunchedEffect(autoRunOnOpen) {
        if (autoRunOnOpen && entries.isEmpty()) {
            runner.runComplianceCycle()
        }
    }

    LaunchedEffect(autoPollEnabled) {
        while (autoPollEnabled) {
            delay(60_000L)
            runner.runComplianceCycle()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("constitutional_audit_log_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Constitutional Audit Log",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Federal Reserve Act & Art. I, § 8 Live Checks",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("audit_log_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val contentMaxWidth = if (maxWidth >= 840.dp) 960.dp else maxWidth

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = contentMaxWidth)
                    .align(Alignment.TopCenter)
                    .testTag("audit_log_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "disclaimer_card") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.amberContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = ConstitutionalAuditLogEngine.VIEWER_DISCLAIMER,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                item(key = "status_strip") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(
                            1.dp,
                            if (summary.chainIntact) brand.emerald.copy(alpha = 0.55f) else MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("audit_log_summary_card"),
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
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        imageVector = if (summary.chainIntact) Icons.Filled.VerifiedUser else Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (summary.chainIntact) brand.emerald else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (summary.chainIntact) "SHA-256 CHAIN VERIFIED" else "CHAIN INTEGRITY ERROR",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (summary.chainIntact) brand.emerald else MaterialTheme.colorScheme.error,
                                    )
                                }
                                Text(
                                    text = "Cycles: ${summary.totalCyclesRun}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Text(
                                text = "Last check (UTC): ${summary.lastRunUtc}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ToolkitMetricTile(label = "PASS", value = "$passCount", accent = brand.emerald, modifier = Modifier.weight(1f))
                                ToolkitMetricTile(label = "WATCH", value = "$watchCount", accent = brand.amber, modifier = Modifier.weight(1f))
                                ToolkitMetricTile(label = "GAP", value = "$gapCount", accent = brand.violet, modifier = Modifier.weight(1f))
                                ToolkitMetricTile(label = "ERROR", value = "$errorCount", accent = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                            }

                            Button(
                                onClick = {
                                    if (!summary.isRunning) {
                                        statusBanner = null
                                        scope.launch { runner.runComplianceCycle() }
                                    }
                                },
                                enabled = !summary.isRunning,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("audit_log_run_btn"),
                            ) {
                                if (summary.isRunning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Running Live Compliance Checks…")
                                } else {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Run Live Compliance Check Cycle")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Auto-poll official endpoints every 60s",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Switch(
                                    checked = autoPollEnabled,
                                    onCheckedChange = { autoPollEnabled = it },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("audit_log_autopoll_switch"),
                                )
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val exported = ConstitutionalAuditLogEngine.exportLogText(entries, summary.chainIntact)
                                        copyAuditLogText(context, "Constitutional Audit Log", exported)
                                        statusBanner = "Copied ${entries.size} hash-chained log entries."
                                    },
                                    enabled = entries.isNotEmpty(),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("audit_log_copy_btn"),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val exported = ConstitutionalAuditLogEngine.exportLogText(entries, summary.chainIntact)
                                        shareAuditLogText(context, "Constitutional & FRA Audit Log", exported)
                                    },
                                    enabled = entries.isNotEmpty(),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("audit_log_share_btn"),
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share")
                                }
                                OutlinedButton(
                                    onClick = {
                                        runner.clearLogs()
                                        statusBanner = "Cleared audit log stream."
                                    },
                                    enabled = entries.isNotEmpty() && !summary.isRunning,
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("audit_log_clear_btn"),
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Clear")
                                }
                            }

                            AnimatedVisibility(visible = statusBanner != null) {
                                Text(
                                    text = statusBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                item(key = "filters_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Filter by citation, check code, or detail") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("audit_log_search_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AuditLogPillar.entries.forEach { pillar ->
                                FilterChip(
                                    selected = selectedPillar == pillar,
                                    onClick = { selectedPillar = pillar },
                                    label = { Text(pillar.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = brand.cyanContainer,
                                        selectedLabelColor = brand.cyan,
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("audit_log_pillar_${pillar.name.lowercase(Locale.US)}"),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AuditLogSeverity.entries.forEach { sev ->
                                FilterChip(
                                    selected = selectedSeverity == sev,
                                    onClick = { selectedSeverity = sev },
                                    label = { Text(sev.label) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("audit_log_sev_${sev.name.lowercase(Locale.US)}"),
                                )
                            }
                        }
                    }
                }

                if (filteredEntries.isEmpty() && !summary.isRunning) {
                    item(key = "empty_state") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (entries.isEmpty()) {
                                    "No checks logged yet. Tap 'Run Live Compliance Check Cycle' to stream real-time Federal Reserve Act & Article I, § 8 checks."
                                } else {
                                    "No log entries match the active filters."
                                },
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                items(items = filteredEntries, key = { it.entryId }) { entry ->
                    AuditLogEntryCard(
                        entry = entry,
                        onOpenSource = { openLogHttps(context, entry.endpointUrl) },
                    )
                }

                item(key = "bottom_spacer") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun AuditLogEntryCard(
    entry: ConstitutionalAuditLogEntry,
    onOpenSource: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var expanded by remember { mutableStateOf(false) }

    val (accent, icon) = when (entry.severity) {
        AuditLogSeverity.PASS -> brand.emerald to Icons.Filled.CheckCircle
        AuditLogSeverity.WATCH -> brand.amber to Icons.Filled.WarningAmber
        AuditLogSeverity.GAP -> brand.violet to Icons.Filled.WarningAmber
        AuditLogSeverity.ERROR -> MaterialTheme.colorScheme.error to Icons.Filled.ErrorOutline
        AuditLogSeverity.ALL -> brand.cyan to Icons.Filled.CheckCircle
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audit_log_entry_${entry.checkCode.lowercase(Locale.US)}_${entry.sequenceNumber}"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(imageVector = icon, contentDescription = entry.severity.label, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${entry.entryId} · ${entry.checkCode}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                }
                Surface(shape = RoundedCornerShape(6.dp), color = accent.copy(alpha = 0.16f)) {
                    Text(
                        text = entry.severity.label,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                }
            }

            Text(entry.checkTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "${entry.citation} · ${entry.pillar.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Result: ${entry.measuredValue} · ${if (entry.httpStatusCode > 0) "HTTP ${entry.httpStatusCode}" else "Statutory Rule"} · ${entry.latencyMs}ms",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = entry.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = entry.timestampUtc,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("audit_log_expand_${entry.sequenceNumber}"),
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Hide cryptographic proof" else "Show cryptographic proof",
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "SHA-256: ${entry.entryHash}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = brand.cyan,
                    )
                    Text(
                        text = "Prev:    ${entry.previousHash}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Source:  ${entry.endpointUrl}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (entry.endpointUrl.startsWith("https://")) {
                        OutlinedButton(
                            onClick = onOpenSource,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Primary Source")
                        }
                    }
                }
            }
        }
    }
}

private fun copyAuditLogText(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareAuditLogText(context: Context, subject: String, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val chooser = Intent.createChooser(sendIntent, subject).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}

private fun openLogHttps(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
