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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.ucc.GovSpendRegulationEngine
import com.example.ucc.SpendActionType
import com.example.ucc.SpendAuditLogEntry
import com.example.ucc.SpendChainVerification
import com.example.ucc.SpendEnforcementPacket
import com.example.ucc.SpendRegulationRule
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun SpendActionWriterPanel(
    initialAgency: String,
    initialAmountUsd: Double,
    initialFinding: String,
    rules: List<SpendRegulationRule>,
    savedPackets: List<SpendEnforcementPacket>,
    onSavePacket: (SpendEnforcementPacket) -> Unit,
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var selectedAction by remember { mutableStateOf(SpendActionType.GAO_FRAUDNET) }
    var agencyOrRecipient by remember(initialAgency) { mutableStateOf(initialAgency) }
    var amountInput by remember(initialAmountUsd) { mutableStateOf(initialAmountUsd.toLong().toString()) }
    var findingSummary by remember(initialFinding) { mutableStateOf(initialFinding) }
    var previewPacket by remember { mutableStateOf<SpendEnforcementPacket?>(null) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("gsr_writer_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enforcement, FOIA & Congressional Petition Writer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SpendActionType.entries.forEach { act ->
                        FilterChip(
                            selected = selectedAction == act,
                            onClick = { selectedAction = act },
                            label = { Text(act.label) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("gsr_act_${act.name}"),
                        )
                    }
                }
                OutlinedTextField(
                    value = agencyOrRecipient,
                    onValueChange = { agencyOrRecipient = it },
                    label = { Text("Target Agency / Recipient Entity") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("gsr_writer_agency_input"),
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = { Text("Amount at Issue (USD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("gsr_writer_amount_input"),
                )
                OutlinedTextField(
                    value = findingSummary,
                    onValueChange = { findingSummary = it },
                    label = { Text("Audit Finding / Statutory Basis") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("gsr_writer_finding_input"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val pkt = GovSpendRegulationEngine.generateEnforcementPacket(
                                actionType = selectedAction,
                                agencyOrRecipient = agencyOrRecipient,
                                amountAtIssueUsd = amountInput.toDoubleOrNull() ?: 0.0,
                                findingSummary = findingSummary,
                                citedRules = rules,
                            )
                            previewPacket = pkt
                            onSavePacket(pkt)
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("gsr_writer_generate_btn"),
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Write & Save Packet")
                    }
                    OutlinedButton(
                        onClick = { onOpenUrl(selectedAction.portalUrl) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("gsr_writer_portal_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open official portal", modifier = Modifier.size(16.dp))
                    }
                }

                previewPacket?.let { pkt ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = brand.emeraldContainer.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("gsr_writer_preview"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Saved Packet: ${pkt.packetId}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                                OutlinedButton(
                                    onClick = { onCopyText(pkt.packetId, pkt.documentText) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy packet", modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(pkt.documentText.take(360) + "…", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                            Text("SHA-256: ${pkt.sha256Digest}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        if (savedPackets.isNotEmpty()) {
            Text("Saved Filing Packets (${savedPackets.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            savedPackets.take(5).forEach { pkt ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${pkt.packetId} · ${pkt.actionType.label}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text("${pkt.agencyOrRecipient} · ${GovSpendRegulationEngine.formatUsd(pkt.amountAtIssueUsd)}", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(
                            onClick = { onCopyText(pkt.packetId, pkt.documentText) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${pkt.packetId}", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpendAuditTrailPanel(
    auditTrail: List<SpendAuditLogEntry>,
    verification: SpendChainVerification,
    onExportJson: () -> Unit,
    onExportHtml: () -> Unit,
    onShareJson: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, if (verification.valid) brand.emerald.copy(alpha = 0.6f) else MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().testTag("gsr_trail_summary_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (verification.valid) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = if (verification.valid) brand.emerald else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "SHA-256 Chain Status: ${verification.detail}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text("Head Hash: ${verification.headHash}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onExportJson,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("gsr_export_json_btn"),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save JSON")
                    }
                    OutlinedButton(
                        onClick = onExportHtml,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("gsr_export_html_btn"),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save HTML")
                    }
                    OutlinedButton(
                        onClick = onShareJson,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("gsr_share_btn"),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share dossier", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (auditTrail.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth().testTag("gsr_trail_empty"),
            ) {
                Text(
                    text = "No spend evaluations recorded yet. Run an evaluation in Tab 3 (Cap & Overrun) to append a SHA-256 linked audit record.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            auditTrail.reversed().forEach { entry ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth().testTag("gsr_trail_entry_${entry.seq}"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("#${entry.seq} · ${entry.programName} (${entry.status})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("${entry.agencyName} · Enacted ${GovSpendRegulationEngine.formatUsd(entry.enactedUsd)} / Obligated ${GovSpendRegulationEngine.formatUsd(entry.obligatedUsd)}", style = MaterialTheme.typography.bodySmall)
                        Text("Hash: ${entry.entryHash.take(28)}… · ${entry.recordedAtUtc}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.emerald)
                    }
                }
            }
        }
    }
}
