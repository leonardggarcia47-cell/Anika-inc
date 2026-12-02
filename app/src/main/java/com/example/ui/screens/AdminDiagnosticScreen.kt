package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RpcNodePingStatus
import com.example.ui.GeminiSmokeTestUiState
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareText
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.AnikaIntegrationToolkit
import com.example.wallet.BaseRpcMetricsStore
import com.example.wallet.BaseRpcPingScheduler
import com.example.wallet.IntegrationStackTarget
import com.example.wallet.RpcEndpointMetric
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDiagnosticScreen(
    roomPingStatuses: List<RpcNodePingStatus> = emptyList(),
    isPingingRpcNodes: Boolean = false,
    smokeTestState: GeminiSmokeTestUiState = GeminiSmokeTestUiState(),
    onPingAllRpcNodes: () -> Unit = {},
    onRunGeminiSmokeTest: () -> Unit = {},
    onDismissSmokeTestError: () -> Unit = {},
    onNotifyMessage: (String) -> Unit = {},
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()
    var metricsList by remember { mutableStateOf(BaseRpcMetricsStore.getAllMetrics()) }
    var selectedStack by remember { mutableStateOf(IntegrationStackTarget.ANDROID_FIREBASE_AI) }
    var workScheduledLabel by remember { mutableStateOf("15m Periodic WorkManager Active") }
    val snackbarHostState = remember { SnackbarHostState() }

    fun refreshInterceptorMetrics() {
        metricsList = BaseRpcMetricsStore.getAllMetrics()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "RPC Diagnostics & Integration Tools",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_diag_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Portal",
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            refreshInterceptorMetrics()
                            scope.launch { snackbarHostState.showSnackbar("Interceptor metrics refreshed.") }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Metrics")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 880.dp)
                    .testTag("admin_diagnostics_list"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "workmanager_header") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.NetworkCheck,
                                        contentDescription = null,
                                        tint = brand.cyan,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Base RPC Health & WorkManager Monitor",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Badge(containerColor = brand.emeraldContainer) {
                                    Text(
                                        text = "Room v8",
                                        color = brand.emerald,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Polls Base Mainnet endpoints every 15 minutes via WorkManager (${workScheduledLabel}) and persists each node's Last Successful Ping timestamp and 502/504 gateway timeout count in Room.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        onPingAllRpcNodes()
                                        refreshInterceptorMetrics()
                                    },
                                    enabled = !isPingingRpcNodes,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("ping_rpc_btn"),
                                ) {
                                    if (isPingingRpcNodes) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Pinging…")
                                    } else {
                                        Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ping & Save Room")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            BaseRpcPingScheduler.schedulePeriodicPing(context)
                                            BaseRpcPingScheduler.triggerImmediatePing(context)
                                        }
                                        workScheduledLabel = "Immediate + 15m Worker Queued"
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Queued BaseRpcPingWorker via WorkManager")
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("schedule_worker_btn"),
                                ) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Queue Worker")
                                }
                            }
                        }
                    }
                }

                item(key = "room_ping_heading") {
                    Text(
                        text = "Room-Persisted Node Ping Timestamps",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (roomPingStatuses.isEmpty()) {
                    item(key = "room_ping_empty") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = brand.amber)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "No Room ping records yet. Tap \"Ping & Save Room\" or wait for the WorkManager task.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(roomPingStatuses, key = { "room_${it.endpointUrl}" }) { status ->
                        RoomRpcPingStatusCard(status = status)
                    }
                }

                item(key = "interceptor_heading") {
                    Text(
                        text = "OkHttp Interceptor Latency Metrics",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                items(metricsList, key = { "metric_${it.url}" }) { metric ->
                    RpcMetricCard(metric = metric)
                }

                item(key = "gemini_smoke_test_card") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_smoke_test_card"),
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
                                        text = "GEMINI ANIKA INC 7.9 • TOOL ADAPTER",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.violet,
                                    )
                                    Text(
                                        text = "Read-Only Smoke Test & Schema Verifier",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                if (smokeTestState.report != null) {
                                    Icon(
                                        imageVector = if (smokeTestState.report.schemaValidationPassed) Icons.Default.CheckCircle else Icons.Default.Warning,
                                        contentDescription = "Smoke Test Result",
                                        tint = if (smokeTestState.report.schemaValidationPassed) brand.emerald else brand.amber,
                                    )
                                }
                            }
                            Text(
                                text = "Executes safe read-only tools (get_coinbase_market_quote & check_base_wallet_status, blocking propose_trade), validates arguments against JSON schema, logs usage_metadata token counts, and verifies function_response round-trip.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Button(
                                onClick = onRunGeminiSmokeTest,
                                enabled = !smokeTestState.isRunning,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("run_smoke_test_btn"),
                            ) {
                                if (smokeTestState.isRunning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Running Read-Only Smoke Test…")
                                } else {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Run Read-Only Smoke Test")
                                }
                            }

                            smokeTestState.errorMessage?.let { err ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = err,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        OutlinedButton(onClick = onDismissSmokeTestError) {
                                            Text("Dismiss")
                                        }
                                    }
                                }
                            }

                            smokeTestState.report?.let { report ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF0F172A), RoundedCornerShape(10.dp))
                                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Model: ${report.modelId} • Read-Only Enforced: ${report.readOnlyEnforced}",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = brand.cyan,
                                        )
                                        Text(
                                            text = "Tools Invoked: ${report.toolsInvoked.joinToString(", ").ifBlank { "none" }}",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = "usage_metadata: prompt=${report.usageMetadata.promptTokens}, candidates=${report.usageMetadata.candidateTokens}, total=${report.usageMetadata.totalTokens}",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = brand.amber,
                                        )
                                        report.validationDetails.forEach { detail ->
                                            Text(
                                                text = "• $detail",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                color = if (detail.startsWith("VALID")) Color(0xFF34D399) else brand.amber,
                                            )
                                        }
                                        HorizontalDivider(color = Color(0xFF334155), modifier = Modifier.padding(vertical = 4.dp))
                                        Text(
                                            text = report.roundTripFinalAnswer,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE2E8F0),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "integration_toolkit_card") {
                    val snippet = remember(selectedStack) {
                        AnikaIntegrationToolkit.generateSnippet(selectedStack)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("integration_toolkit_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Code, contentDescription = null, tint = brand.emerald)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "GEMINI ANIKA INC 7.9 • INTEGRATION TOOLS (v0.2)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.emerald,
                                    )
                                    Text(
                                        text = "Drop-In Gemini Adapter & Tool Router Exporter",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IntegrationStackTarget.entries.forEach { target ->
                                    FilterChip(
                                        selected = selectedStack == target,
                                        onClick = { selectedStack = target },
                                        label = { Text(target.label) },
                                        modifier = Modifier.testTag("stack_chip_${target.name}"),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0A0F1C), RoundedCornerShape(10.dp))
                                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = snippet,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color(0xFFCBD5E1),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        copyToClipboard(context, selectedStack.label, snippet)
                                        onNotifyMessage("Copied ${selectedStack.label} integration code")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy Code")
                                }
                                Button(
                                    onClick = {
                                        shareText(
                                            context = context,
                                            title = "ANIKA ${selectedStack.label} Integration Adapter",
                                            content = snippet,
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share Adapter")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoomRpcPingStatusCard(status: RpcNodePingStatus) {
    val brand = LocalAnikaBrandColors.current
    val hasGatewayTimeout = status.gatewayTimeoutCount > 0 || status.lastHttpStatus == 502 || status.lastHttpStatus == 504

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (!status.isHealthy && hasGatewayTimeout) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = status.endpointUrl,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                )
                Badge(
                    containerColor = if (status.isHealthy) brand.emeraldContainer else MaterialTheme.colorScheme.error,
                ) {
                    Text(
                        text = if (status.isHealthy) "PING OK" else "FAIL (${status.lastHttpStatus})",
                        color = if (status.isHealthy) brand.emerald else MaterialTheme.colorScheme.onError,
                    )
                }
            }
            Text(
                text = "Last Successful Ping: ${status.lastSuccessfulPingUtc ?: "Never"}",
                style = MaterialTheme.typography.bodySmall,
                color = if (status.lastSuccessfulPingUtc != null) brand.emerald else brand.amber,
                fontWeight = FontWeight.SemiBold,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricItem("Latency", "${status.lastLatencyMs} ms")
                MetricItem("Block", status.lastBlockNumber?.toString() ?: "—")
                MetricItem("502/504 Count", "${status.gatewayTimeoutCount}")
                MetricItem("Streak Fail", "${status.consecutiveFailures}")
            }
            status.lastErrorMessage?.let { err ->
                Text(
                    text = "Error: $err",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
fun RpcMetricCard(metric: RpcEndpointMetric) {
    val isGatewayError = metric.gatewayTimeoutCount > 0 || metric.lastStatus == 502 || metric.lastStatus == 504
    val isHealthy = metric.successCount > 0 && !isGatewayError

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isGatewayError) MaterialTheme.colorScheme.errorContainer
            else if (isHealthy) MaterialTheme.colorScheme.surfaceVariant
            else MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = metric.url,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                )
                if (isGatewayError) {
                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                        Text("Gateway Error (502/504)", color = MaterialTheme.colorScheme.onError)
                    }
                } else if (isHealthy) {
                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                        Text("Healthy", color = MaterialTheme.colorScheme.onPrimary)
                    }
                } else {
                    Badge { Text("Idle / Untested") }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricItem("Successes", "${metric.successCount}")
                MetricItem("Errors", "${metric.errorCount}")
                MetricItem("502/504 Timeouts", "${metric.gatewayTimeoutCount}")
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricItem("Last Latency", "${metric.lastLatencyMs} ms")
                MetricItem("Avg Latency", "${metric.avgLatencyMs} ms")
                MetricItem("Last Status", if (metric.lastStatus == 0) "N/A" else metric.lastStatus.toString())
            }
        }
    }
}

@Composable
fun MetricItem(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}
