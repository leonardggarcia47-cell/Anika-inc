package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bridge.CloudBridgeClient
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.DeployArtifactKind
import com.example.bridge.GoogleDeployArtifact
import com.example.bridge.GoogleDeploymentAndProbesEngine
import com.example.bridge.GoogleEndpointProbeResult
import com.example.bridge.OkHttpConnectionTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

@Composable
fun GoogleDeploymentConsoleCard(
    bridgeBaseUrl: String,
    onCopyText: (String, String) -> Unit,
    transport: ConnectionHttpTransport = remember { OkHttpConnectionTransport() },
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var projectId by remember { mutableStateOf(CloudBridgeClient.DEFAULT_PROJECT_ID) }
    var region by remember { mutableStateOf(CloudBridgeClient.DEFAULT_REGION) }
    var serviceName by remember { mutableStateOf("anika-google-bridge") }
    var serviceAccount by remember { mutableStateOf("anika-google-bridge@${CloudBridgeClient.DEFAULT_PROJECT_ID}.iam.gserviceaccount.com") }
    var selectedKind by remember { mutableStateOf(DeployArtifactKind.GCLOUD_DEPLOY_SH) }
    var artifact by remember { mutableStateOf<GoogleDeployArtifact?>(null) }

    var probing by remember { mutableStateOf(false) }
    var probes by remember { mutableStateOf<List<GoogleEndpointProbeResult>>(emptyList()) }
    var statusText by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("google_deploy_console_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(22.dp))
                Column {
                    Text(
                        text = "Google Upgrade & Deployment Console",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "All active engines upgraded to gemini-4-hydrogen · zero device API keys",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                    )
                }
            }

            GoogleDeploymentAndProbesEngine.upgradedSystemsMatrix.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.systemName, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text(row.upgradedSpec, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(row.securityMode, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                }
            }

            HorizontalDivider()

            Button(
                onClick = {
                    probing = true
                    scope.launch {
                        val res = GoogleDeploymentAndProbesEngine.runLiveConnectionProbes(bridgeBaseUrl, transport)
                        probes = res
                        probing = false
                        statusText = GoogleDeploymentAndProbesEngine.formatProbeSummary(res)
                    }
                },
                enabled = !probing,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("google_probe_connections_btn"),
            ) {
                Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (probing) "Probing Google Endpoints..." else "Run Live Google Connection Probes")
            }

            probes.forEach { p ->
                val color = if (p.ok) brand.emerald else brand.amber
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (p.ok) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                        contentDescription = if (p.ok) "Reachable" else "Unreachable",
                        tint = color,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text(p.detail, style = MaterialTheme.typography.labelSmall, color = color)
                    }
                }
            }

            HorizontalDivider()

            Text("Generate Deployment Manifest (Secret Manager + WIF)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = projectId,
                    onValueChange = { projectId = it },
                    label = { Text("GCP Project ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = region,
                    onValueChange = { region = it },
                    label = { Text("Region") },
                    singleLine = true,
                    modifier = Modifier.weight(0.6f),
                )
            }
            OutlinedTextField(
                value = serviceName,
                onValueChange = { serviceName = it },
                label = { Text("Cloud Run Service Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = serviceAccount,
                onValueChange = { serviceAccount = it },
                label = { Text("Service Account Email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DeployArtifactKind.entries.forEach { k ->
                    FilterChip(
                        selected = selectedKind == k,
                        onClick = { selectedKind = k },
                        label = { Text(k.label) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("deploy_kind_${k.name.lowercase()}"),
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    val generated = GoogleDeploymentAndProbesEngine.generateDeployArtifact(
                        kind = selectedKind,
                        projectId = projectId,
                        region = region,
                        serviceName = serviceName,
                        bridgeServiceAccount = serviceAccount,
                    )
                    artifact = generated
                    statusText = "Generated ${generated.kind.fileName} (SHA-256 ${generated.sha256.take(12)}...)."
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("google_generate_deploy_btn"),
            ) {
                Text("Generate ${selectedKind.fileName}")
            }

            statusText?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = brand.emerald,
                    modifier = Modifier.testTag("google_deploy_status"),
                )
            }

            artifact?.let { art ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("google_deploy_artifact_preview"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${art.kind.fileName} · SHA-256 ${art.sha256.take(16)}...",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = brand.emerald,
                            )
                            IconButton(
                                onClick = {
                                    onCopyText(art.kind.fileName, art.content)
                                    statusText = "Copied ${art.kind.fileName}."
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("google_copy_deploy_btn"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${art.kind.fileName}")
                            }
                        }
                        Text(
                            text = art.content.take(900),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
