package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wifi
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bridge.A2aDiscoveryResult
import com.example.bridge.AndroidPlatformToolsEngine
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.ConnectionsHubEngine
import com.example.bridge.FirebaseGeminiCapabilityAiClient
import com.example.bridge.GeminiCapabilityAiClient
import com.example.bridge.GeminiCapabilityStudioEngine
import com.example.bridge.GeminiCapabilityTarget
import com.example.bridge.GeneratedGeminiCapability
import com.example.bridge.LocalRouterTool
import com.example.bridge.LocalToolCallReceipt
import com.example.bridge.McpProbeResult
import com.example.bridge.OkHttpConnectionTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiCapabilityStudioCard(
    onCopyText: (String, String) -> Unit,
    aiClient: GeminiCapabilityAiClient = remember { FirebaseGeminiCapabilityAiClient() },
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTarget by remember { mutableStateOf(GeminiCapabilityTarget.APP_FUNCTION) }
    var capName by remember { mutableStateOf("AnikaAuditLookup") }
    var capObjective by remember { mutableStateOf("Query Anika Inc verified status, audit hashes, and Google Bridge health.") }
    var activeCapability by remember { mutableStateOf<GeneratedGeminiCapability?>(null) }
    var streamingText by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var genError by remember { mutableStateOf<String?>(null) }
    var savedCaps by remember { mutableStateOf(GeminiCapabilityStudioEngine.loadSavedCapabilities(context)) }
    var lastToolReceipt by remember { mutableStateOf<LocalToolCallReceipt?>(null) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("gemini_capability_studio_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = "Gemini Capability Studio", tint = brand.violet)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GEMINI CAPABILITY & TOOL STUDIO",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.violet,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "AppFunctions • AI Tool Calls • MCP • A2A • Schemas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Text(
                text = "Build reusable Gemini capabilities using instant deterministic compilation or live Firebase.ai (gemini-4-hydrogen LOW → gemini-3.5-flash-lite failover). Zero API keys on device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GeminiCapabilityTarget.entries.forEach { target ->
                    FilterChip(
                        selected = selectedTarget == target,
                        onClick = { selectedTarget = target },
                        label = { Text(target.label) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cap_target_${target.name.lowercase()}"),
                    )
                }
            }

            OutlinedTextField(
                value = capName,
                onValueChange = { capName = it },
                label = { Text("Capability Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cap_name_input"),
            )

            OutlinedTextField(
                value = capObjective,
                onValueChange = { capObjective = it },
                label = { Text("Capability Objective") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("cap_objective_input"),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        genError = null
                        streamingText = ""
                        activeCapability = GeminiCapabilityStudioEngine.compileDeterministicSpec(
                            name = capName,
                            target = selectedTarget,
                            objective = capObjective,
                        )
                    },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cap_compile_instant_btn"),
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Instant Spec")
                }
                Button(
                    onClick = {
                        if (isGenerating) return@Button
                        isGenerating = true
                        genError = null
                        streamingText = ""
                        scope.launch {
                            aiClient.generateCapabilityStream(
                                name = capName,
                                target = selectedTarget,
                                objective = capObjective,
                                onPartial = { partial -> streamingText = partial },
                            ).fold(
                                onSuccess = { built ->
                                    activeCapability = built
                                    isGenerating = false
                                },
                                onFailure = { err ->
                                    genError = err.localizedMessage ?: "Gemini generation failed."
                                    isGenerating = false
                                },
                            )
                        }
                    },
                    enabled = !isGenerating,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cap_generate_gemini_btn"),
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("Streaming...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Build w/ Gemini")
                    }
                }
            }

            genError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth().testTag("cap_error_banner"),
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            if (isGenerating && streamingText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = streamingText.take(600),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            AnimatedVisibility(visible = activeCapability != null) {
                activeCapability?.let { cap ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("cap_artifact_preview"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${cap.name} • ${cap.target.label} (${cap.modelUsed})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = brand.emerald,
                            )
                            Text(
                                text = cap.codeArtifact,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 18,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${cap.integrationNotes}\nSHA-256: ${cap.sha256Digest.take(28)}…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onCopyText(cap.name, cap.codeArtifact) },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cap_copy_btn"),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                                Button(
                                    onClick = {
                                        savedCaps = GeminiCapabilityStudioEngine.saveCapability(context, cap)
                                    },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cap_save_btn"),
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Save (${savedCaps.size})")
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Local Function-Calling Router Tester",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LocalRouterTool.entries.forEach { tool ->
                    OutlinedButton(
                        onClick = {
                            lastToolReceipt = GeminiCapabilityStudioEngine.executeLocalRouterTool(context, tool)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("router_tool_btn_${tool.name.lowercase()}"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tool.title)
                    }
                }
            }

            lastToolReceipt?.let { rec ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.cyanContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("router_tool_receipt"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${rec.toolName} • ${rec.status} • ${rec.latencyMs}ms",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = brand.cyan,
                        )
                        Text(
                            text = rec.responseJson,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 14,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "SHA-256: ${rec.sha256Digest.take(28)}…",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (savedCaps.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Saved Capabilities (${savedCaps.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                savedCaps.take(5).forEach { cap ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().testTag("saved_cap_${cap.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cap.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${cap.target.label} • ${cap.sha256Digest.take(12)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { onCopyText(cap.name, cap.codeArtifact) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${cap.name}", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { savedCaps = GeminiCapabilityStudioEngine.deleteCapability(context, cap.id) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${cap.name}", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectionsHubCard(
    onCopyText: (String, String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    transport: ConnectionHttpTransport = remember { OkHttpConnectionTransport() },
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var mcpUrl by remember { mutableStateOf(ConnectionsHubEngine.presetMcpEndpoints.first().second) }
    var mcpProbing by remember { mutableStateOf(false) }
    var mcpResult by remember { mutableStateOf<McpProbeResult?>(null) }

    var a2aUrl by remember { mutableStateOf(ConnectionsHubEngine.presetA2aHosts.first().second) }
    var a2aProbing by remember { mutableStateOf(false) }
    var a2aResult by remember { mutableStateOf<A2aDiscoveryResult?>(null) }

    val connectors = remember { ConnectionsHubEngine.googleConnectorMatrix() }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("connections_hub_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Hub, contentDescription = "Connections Hub", tint = brand.cyan)
                Column {
                    Text(
                        text = "MCP • A2A • GOOGLE WORKSPACE CONNECTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Live Protocol Probes & Connector Matrix",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // MCP Probe
            OutlinedTextField(
                value = mcpUrl,
                onValueChange = { mcpUrl = it },
                label = { Text("Remote MCP Server Endpoint") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("mcp_endpoint_input"),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (mcpProbing) return@Button
                        mcpProbing = true
                        scope.launch {
                            mcpResult = ConnectionsHubEngine.probeMcpServer(mcpUrl, transport = transport)
                            mcpProbing = false
                        }
                    },
                    enabled = !mcpProbing,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("mcp_probe_btn"),
                ) {
                    Text(if (mcpProbing) "Probing..." else "Probe MCP Tools")
                }
                OutlinedButton(
                    onClick = { onCopyText("Anika A2A Agent Card", ConnectionsHubEngine.buildAnikaAgentCardJson()) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("copy_anika_a2a_card_btn"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("A2A Card")
                }
            }
            mcpResult?.let { res ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (res.reachable) brand.emeraldContainer.copy(alpha = 0.3f) else brand.amberContainer.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth().testTag("mcp_probe_result"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (res.reachable) "MCP ONLINE (${res.latencyMs}ms)" else "MCP UNREACHABLE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (res.reachable) brand.emerald else brand.amber,
                        )
                        Text(res.summary, style = MaterialTheme.typography.bodySmall)
                        if (res.toolNames.isNotEmpty()) {
                            Text(
                                "Tools: ${res.toolNames.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // A2A Probe
            OutlinedTextField(
                value = a2aUrl,
                onValueChange = { a2aUrl = it },
                label = { Text("A2A Agent Host (/.well-known/agent.json)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("a2a_host_input"),
            )
            Button(
                onClick = {
                    if (a2aProbing) return@Button
                    a2aProbing = true
                    scope.launch {
                        a2aResult = ConnectionsHubEngine.probeA2aAgentCard(a2aUrl, transport = transport)
                        a2aProbing = false
                    }
                },
                enabled = !a2aProbing,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("a2a_probe_btn"),
            ) {
                Text(if (a2aProbing) "Discovering..." else "Discover A2A Agent Card")
            }
            a2aResult?.let { res ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (res.reachable) brand.emeraldContainer.copy(alpha = 0.3f) else brand.amberContainer.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth().testTag("a2a_probe_result"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (res.reachable) "A2A DISCOVERED (${res.latencyMs}ms)" else "A2A UNREACHABLE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (res.reachable) brand.emerald else brand.amber,
                        )
                        Text(res.summary, style = MaterialTheme.typography.bodySmall)
                        if (res.skills.isNotEmpty()) {
                            Text("Skills: ${res.skills.joinToString(", ")}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Google Cloud, Workspace & Android Connector Matrix (${connectors.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            connectors.forEach { conn ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${conn.name} • ${conn.statusLabel}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("${conn.category} · ${conn.protocolOrScope}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = { onOpenExternalUrl(conn.consoleUrl) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open ${conn.name}", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AndroidPlatformToolsCard(
    onCopyText: (String, String) -> Unit,
    onRunBackgroundCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current

    var telemetry by remember { mutableStateOf(AndroidPlatformToolsEngine.captureTelemetry(context)) }
    var policyAudit by remember { mutableStateOf(AndroidPlatformToolsEngine.auditManifestPermissions(context)) }
    var wmJobs by remember { mutableStateOf(AndroidPlatformToolsEngine.inspectWorkManagerJobs(context)) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("android_platform_tools_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Android, contentDescription = "Android Platform Tools", tint = brand.emerald)
                    Column {
                        Text(
                            text = "ANDROID PLATFORM & POLICY TOOLKIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Live Telemetry • Policy Audit • System Intents",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        telemetry = AndroidPlatformToolsEngine.captureTelemetry(context)
                        policyAudit = AndroidPlatformToolsEngine.auditManifestPermissions(context)
                        wmJobs = AndroidPlatformToolsEngine.inspectWorkManagerJobs(context)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("android_tools_refresh_btn"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh Android diagnostics")
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().testTag("android_telemetry_box"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${telemetry.manufacturer} ${telemetry.model} • Android ${telemetry.releaseVersion} (API ${telemetry.sdkInt})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "RAM: ${telemetry.availRamMb}/${telemetry.totalRamMb} MB • CPU: ${telemetry.cpuCores} cores • ABI: ${telemetry.supportedAbis}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = "Display: ${telemetry.refreshRateHz.toInt()} Hz (${telemetry.rotationLabel}) • Net: ${telemetry.networkTransport} (metered=${telemetry.isMetered}) • PowerSave=${telemetry.isPowerSaveMode}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = "App v${telemetry.appVersion} • Firebase Apps: ${telemetry.firebaseAppCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (policyAudit.isCreatorCompliant) brand.emeraldContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, if (policyAudit.isCreatorCompliant) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().testTag("android_policy_audit_box"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (policyAudit.isCreatorCompliant) Icons.Filled.CheckCircle else Icons.Filled.Shield,
                            contentDescription = null,
                            tint = if (policyAudit.isCreatorCompliant) brand.emerald else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (policyAudit.isCreatorCompliant) {
                                "Play Creator Program Manifest: PASS (${policyAudit.declaredPermissions.size} perms)"
                            } else {
                                "Prohibited Permissions Flagged: ${policyAudit.prohibitedHits.size}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "targetSdk=${policyAudit.targetSdk} • minSdk=${policyAudit.minSdk} • Sensitive=${policyAudit.sensitiveHits.size} • SHA-256=${policyAudit.sha256Digest.take(20)}…",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    OutlinedButton(
                        onClick = {
                            val report = "Package: ${policyAudit.packageName}\nCompliant: ${policyAudit.isCreatorCompliant}\nProhibited: ${policyAudit.prohibitedHits}\nSensitive: ${policyAudit.sensitiveHits}\nDeclared:\n${policyAudit.declaredPermissions.joinToString("\n")}\nSHA-256: ${policyAudit.sha256Digest}"
                            onCopyText("Play Creator Audit", report)
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("android_copy_audit_btn"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Manifest Audit")
                    }
                }
            }

            Text("WorkManager Background Queues", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            wmJobs.forEach { job ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(job.uniqueName, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                        Text("${job.stateLabel} (#${job.runAttemptCount})", style = MaterialTheme.typography.labelSmall, color = brand.cyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Button(
                onClick = onRunBackgroundCheck,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("android_run_bg_check_btn"),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Run Google Background Check Now")
            }

            HorizontalDivider()

            Text("Zero-Permission Android System Launchers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { AndroidPlatformToolsEngine.launchSystemIntent(context, "share_summary") },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("android_intent_share"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share Report")
                }
                OutlinedButton(
                    onClick = { AndroidPlatformToolsEngine.launchSystemIntent(context, "calendar_event") },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("android_intent_calendar"),
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Calendar")
                }
                OutlinedButton(
                    onClick = { AndroidPlatformToolsEngine.launchSystemIntent(context, "notifications") },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("android_intent_notifications"),
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Notifications")
                }
                OutlinedButton(
                    onClick = { AndroidPlatformToolsEngine.launchSystemIntent(context, "app_details") },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("android_intent_app_details"),
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("App Info")
                }
                OutlinedButton(
                    onClick = { AndroidPlatformToolsEngine.launchSystemIntent(context, "wifi") },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("android_intent_wifi"),
                ) {
                    Icon(Icons.Filled.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Network")
                }
            }
        }
    }
}
