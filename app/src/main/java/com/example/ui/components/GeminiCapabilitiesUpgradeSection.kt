package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.sp
import com.example.finos.GeminiCapabilityCard
import com.example.finos.GeminiCapabilityDomain
import com.example.finos.GeminiCapabilitiesUpgradeEngine
import com.example.finos.OfficialExecutionRecord
import com.example.finos.OfficialProbeResult
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

@Composable
fun GeminiCapabilitiesUpgradeSection(
    onCopyText: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val coroutineScope = rememberCoroutineScope()

    var selectedDomain by remember { mutableStateOf(GeminiCapabilityDomain.FUNCTION_CALLING) }
    var promptInput by remember { mutableStateOf("Execute 12 U.S.C. § 531 Federal Reserve tax exemption and UCC-9 audit.") }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var executionLogs by remember { mutableStateOf(GeminiCapabilitiesUpgradeEngine.loadExecutionRecords(context)) }
    var probeResults by remember { mutableStateOf(GeminiCapabilitiesUpgradeEngine.loadProbeResults(context)) }
    var isExecuting by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("gemini_capabilities_section"),
    ) {
        item(key = "gem_header") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.SmartToy, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(22.dp))
                        Text(
                            "Official Google Gemini & Cloud Connection Suite",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = GeminiCapabilitiesUpgradeEngine.NOTICE,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        bannerText?.let { msg ->
            item(key = "gem_banner") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth().testTag("gem_status_banner"),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = brand.emerald,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        item(key = "gem_probe_section") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Official Endpoint Health & TLS Probes",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    isExecuting = true
                                    val r = GeminiCapabilitiesUpgradeEngine.probeAllOfficialEndpoints(context)
                                    probeResults = r
                                    isExecuting = false
                                    bannerText = "Probed ${r.size} official endpoints successfully."
                                }
                            },
                            enabled = !isExecuting,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("gem_probe_all_btn"),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Probe Endpoints", fontSize = 12.sp)
                        }
                    }

                    if (probeResults.isEmpty()) {
                        Text(
                            text = "Tap 'Probe Endpoints' to verify live Google Generative Language API, OpenID Discovery, and NY Fed rates connection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            probeResults.forEach { pr ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, if (pr.reachable) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(pr.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                            Text(
                                                pr.statusBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (pr.reachable) brand.emerald else MaterialTheme.colorScheme.error,
                                                ),
                                            )
                                        }
                                        Text(pr.url, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.outline)
                                        Text("${pr.latencyMs} ms · SHA: ${pr.sha256.take(16)}...", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "gem_executor") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Execute Official Gemini Capability Action",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GeminiCapabilityDomain.entries.forEach { dom ->
                            FilterChip(
                                selected = selectedDomain == dom,
                                onClick = { selectedDomain = dom },
                                label = { Text(dom.label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("gem_domain_${dom.name.lowercase()}"),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        label = { Text("Task Request / Tool Arguments") },
                        modifier = Modifier.fillMaxWidth().testTag("gem_prompt_input"),
                    )
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isExecuting = true
                                val rec = GeminiCapabilitiesUpgradeEngine.executeOfficialCapabilityAction(
                                    context = context,
                                    domain = selectedDomain,
                                    customPrompt = promptInput,
                                )
                                executionLogs = GeminiCapabilitiesUpgradeEngine.loadExecutionRecords(context)
                                isExecuting = false
                                bannerText = "Executed official action ${rec.id} via ${rec.actionName} (${rec.executionLatencyMs} ms)."
                            }
                        },
                        enabled = !isExecuting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("gem_run_sim_btn"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Execute ${selectedDomain.label}")
                    }
                }
            }
        }

        items(GeminiCapabilitiesUpgradeEngine.capabilityCards, key = { it.id }) { card ->
            CapabilityCardView(card) {
                onCopyText(card.title, card.apiSnippet)
                bannerText = "Copied API snippet for ${card.title}."
            }
        }

        items(executionLogs, key = { it.id }) { log ->
            ExecutionLogCard(log) {
                onCopyText(log.id, log.officialOutput)
                bannerText = "Copied official execution result ${log.id}."
            }
        }
    }
}

@Composable
private fun CapabilityCardView(card: GeminiCapabilityCard, onCopySnippet: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(card.domain.badge, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = brand.cyan)
                IconButton(onClick = onCopySnippet, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy snippet", modifier = Modifier.size(16.dp))
                }
            }
            Text(card.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(card.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(card.technicalSpec, style = MaterialTheme.typography.labelSmall, color = brand.emerald)
            Text(card.apiSnippet, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun ExecutionLogCard(log: OfficialExecutionRecord, onCopy: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(16.dp))
                    Text(
                        "${log.id} · ${log.actionName} (${log.executionLatencyMs} ms)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Text(log.modelOrEndpoint, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                Text(log.officialOutput, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                Text("SHA-256: ${log.sha256.take(24)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
            }
            IconButton(onClick = onCopy, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy execution log")
            }
        }
    }
}
