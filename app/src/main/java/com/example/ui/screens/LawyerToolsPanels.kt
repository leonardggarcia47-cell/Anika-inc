package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ucc.LawyerToolsAndConnectionsEngine
import com.example.ucc.LegalConnectionProbeStatus
import com.example.ucc.LegalSearchSnapshot
import com.example.ucc.OfficialLegalCategory
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun LegalResearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    isLoading: Boolean,
    snapshot: LegalSearchSnapshot?,
    onSearchCourtListener: () -> Unit,
    onSearchEcfr: () -> Unit,
    onSearchFedReg: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSendToDrafter: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("law_research_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Live Case Law, CFR & Federal Register Research", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Legal Issue, Statute, or Case Query") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("law_research_query_input"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSearchCourtListener,
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("law_search_cases_btn"),
                    ) {
                        Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Case Law")
                    }
                    OutlinedButton(
                        onClick = onSearchEcfr,
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("law_search_ecfr_btn"),
                    ) {
                        Icon(Icons.Filled.Balance, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("eCFR")
                    }
                    OutlinedButton(
                        onClick = onSearchFedReg,
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("law_search_fedreg_btn"),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("FedReg")
                    }
                }
                if (isLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Querying official legal repositories…", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (snapshot == null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth().testTag("law_research_empty"),
            ) {
                Text(
                    text = "Search live judicial opinions via CourtListener v4, codified rules via eCFR, or agency legal notices via the Federal Register API.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (snapshot.success) brand.emeraldContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, if (snapshot.success) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().testTag("law_research_summary"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(snapshot.sourceLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(snapshot.summary, style = MaterialTheme.typography.bodySmall)
                    if (snapshot.errorMessage != null) {
                        Text(snapshot.errorMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            snapshot.caseHits.forEach { hit ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(hit.caseName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${hit.court} · ${hit.citation} · Filed ${hit.dateFiled}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                        if (hit.snippet.isNotBlank()) {
                            Text(hit.snippet.take(220), style = MaterialTheme.typography.bodySmall)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenUrl(hit.url) },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Read Opinion")
                            }
                            OutlinedButton(
                                onClick = { onSendToDrafter(hit.caseName, "Precedent: ${hit.caseName}, ${hit.citation} (${hit.court}, ${hit.dateFiled})") },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            ) {
                                Text("Cite in Brief")
                            }
                        }
                    }
                }
            }

            snapshot.ecfrHits.forEach { hit ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${hit.sectionLabel} — ${hit.heading}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(hit.hierarchy, style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                        OutlinedButton(
                            onClick = { onOpenUrl(hit.url) },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Text("Open Official eCFR")
                        }
                    }
                }
            }

            snapshot.fedRegHits.forEach { hit ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(hit.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${hit.docType} · ${hit.agencies} · ${hit.publicationDate}", style = MaterialTheme.typography.labelSmall, color = brand.violet)
                        OutlinedButton(
                            onClick = { onOpenUrl(hit.htmlUrl) },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Text("Open Federal Register Doc")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OfficialLegalConnectionsPanel(
    probeResults: List<LegalConnectionProbeStatus>,
    isProbing: Boolean,
    onRunProbes: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var category by remember { mutableStateOf(OfficialLegalCategory.ALL) }
    var filterQuery by remember { mutableStateOf("") }

    val connections = remember(category, filterQuery) {
        LawyerToolsAndConnectionsEngine.filterConnections(category, filterQuery)
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("law_conn_header_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Official Courts, Bar & Statutory API Connections", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Button(
                    onClick = onRunProbes,
                    enabled = !isProbing,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("law_probe_connections_btn"),
                ) {
                    if (isProbing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Verifying Live Legal Endpoints…")
                    } else {
                        Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run Live Official Connection Diagnostics")
                    }
                }
                if (probeResults.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.testTag("law_probe_results")) {
                        probeResults.forEach { p ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (p.healthy) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (p.healthy) brand.emerald else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(p.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Text("${p.detail} · ${p.latencyMs}ms", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    label = { Text("Filter courts, PACER, WSBA, eCFR, FOIA…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("law_conn_filter_input"),
                )
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OfficialLegalCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
            }
        }

        connections.forEach { conn ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth().testTag("law_conn_${conn.id}"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(conn.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Surface(shape = RoundedCornerShape(6.dp), color = brand.cyanContainer) {
                            Text(conn.authNote, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = brand.cyan, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(conn.authority, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(conn.scope, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { onOpenUrl(conn.portalUrl) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Official Portal")
                    }
                }
            }
        }
    }
}
