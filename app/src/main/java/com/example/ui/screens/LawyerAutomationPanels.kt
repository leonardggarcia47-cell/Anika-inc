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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ucc.AutomationModuleTool
import com.example.ucc.CitationAuditReport
import com.example.ucc.LedesBillingEntry
import com.example.ucc.LegalAutomationToolsEngine
import com.example.ucc.LegalPlaybookExecutionReceipt
import com.example.ucc.LitigationCascadePacket
import com.example.ucc.PrivilegeBasis
import com.example.ucc.PrivilegeLogEntry
import com.example.ucc.RedactionResult
import com.example.ucc.UccHttpTransport
import com.example.ucc.UtbmsTaskCode
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun LawyerAutomationPanel(
    transport: UccHttpTransport,
    onCopyText: (String, String) -> Unit,
    onExportFile: (fileName: String, content: String) -> Unit,
    onNotify: (String) -> Unit,
    onDataChanged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTool by remember { mutableStateOf(AutomationModuleTool.PLAYBOOKS) }

    var playbookMatter by remember { mutableStateOf("Anika Inc. v. Counterparty") }
    var playbookInput by remember { mutableStateOf("See 590 U.S. 296, 5 U.S.C. § 552, and RCW 42.56.520. Email legal@example.com.") }
    var playbookReceipts by remember { mutableStateOf(LegalAutomationToolsEngine.loadPlaybookReceipts(context)) }

    var citeInput by remember { mutableStateOf("Pursuant to 590 U.S. 296, 48 C.F.R. § 9.104-1, 5 U.S.C. § 552, RCW 42.56.520, and FRCP Rule 37(e).") }
    var citeLoading by remember { mutableStateOf(false) }
    var citeReport by remember { mutableStateOf<CitationAuditReport?>(null) }

    var cascadeMatter by remember { mutableStateOf("Anika Inc. v. Counterparty") }
    var cascadeTrigger by remember { mutableStateOf("2026-12-30") }
    var cascadeUsParty by remember { mutableStateOf(false) }
    var cascadePacket by remember { mutableStateOf<LitigationCascadePacket?>(null) }

    var privEntries by remember { mutableStateOf(LegalAutomationToolsEngine.loadPrivilegeLog(context)) }
    var privAuthor by remember { mutableStateOf("General Counsel") }
    var privRecipients by remember { mutableStateOf("Board of Directors") }
    var privBasis by remember { mutableStateOf(PrivilegeBasis.ATTORNEY_CLIENT) }
    var privDesc by remember { mutableStateOf("Confidential legal opinion analyzing Art. I § 9 appropriation obligations.") }

    var redactInput by remember { mutableStateOf("SSN 123-45-6789, EIN 12-3456789, DOB 04/12/1988, acct 123456789012, email counsel@example.com, tel 206-555-0199.") }
    var redactResult by remember { mutableStateOf<RedactionResult?>(null) }

    var ledesEntries by remember { mutableStateOf(LegalAutomationToolsEngine.loadLedesEntries(context)) }
    var ledesTask by remember { mutableStateOf(UtbmsTaskCode.L310) }
    var ledesHours by remember { mutableStateOf("2.5") }
    var ledesRate by remember { mutableStateOf("425") }
    var ledesDesc by remember { mutableStateOf("Drafted FRCP 34 document requests and privilege protocol") }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AutomationModuleTool.entries.forEach { tool ->
                FilterChip(
                    selected = selectedTool == tool,
                    onClick = { selectedTool = tool },
                    label = { Text(tool.label) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag(tool.tag),
                )
            }
        }

        when (selectedTool) {
            AutomationModuleTool.PLAYBOOKS -> {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("law_auto_playbooks_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("One-Tap Legal Automation Playbooks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = playbookMatter,
                            onValueChange = { playbookMatter = it },
                            label = { Text("Matter / Case Caption") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("law_pb_matter_input"),
                        )
                        OutlinedTextField(
                            value = playbookInput,
                            onValueChange = { playbookInput = it },
                            label = { Text("Brief / Facts / Evidence Input") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("law_pb_input"),
                        )
                    }
                }
                LegalAutomationToolsEngine.playbooks.forEach { pb ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("law_pb_card_${pb.id}"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(pb.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(pb.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${pb.governingCitation} · Steps: ${pb.stepLabels.joinToString(" → ")}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                            Button(
                                onClick = {
                                    val rec = LegalAutomationToolsEngine.executePlaybook(context, pb, playbookMatter, playbookInput)
                                    playbookReceipts = LegalAutomationToolsEngine.loadPlaybookReceipts(context)
                                    onDataChanged()
                                    onNotify(rec.summaryText)
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("law_pb_run_${pb.id}"),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Run Automated Playbook")
                            }
                        }
                    }
                }
                playbookReceipts.take(4).forEach { rec: LegalPlaybookExecutionReceipt ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = brand.emeraldContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("law_pb_receipt_${rec.receiptId}"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${rec.receiptId} · ${rec.title}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                            rec.stepOutputs.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                            Text("SHA-256: ${rec.sha256Digest.take(28)}…", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            AutomationModuleTool.CITATIONS -> {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("law_cite_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Citation Extractor & CourtListener v4 Verifier", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = citeInput,
                            onValueChange = { citeInput = it },
                            label = { Text("Paste brief, memo, or filing excerpt") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("law_cite_input"),
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    citeLoading = true
                                    citeReport = LegalAutomationToolsEngine.verifyCitationsWithCourtListener(transport, citeInput)
                                    citeLoading = false
                                }
                            },
                            enabled = !citeLoading,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("law_cite_verify_btn"),
                        ) {
                            if (citeLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text("Verifying via CourtListener v4…")
                            } else {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Extract & Verify Citations")
                            }
                        }
                        citeReport?.let { rep ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = brand.emeraldContainer.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("law_cite_report"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(rep.summary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                                    rep.citations.forEach { c ->
                                        Text(
                                            "• ${c.rawText} [${c.type}] — ${c.verifiedStatus}${c.caseName?.let { " ($it)" }.orEmpty()}",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    Text("SHA-256: ${rep.sha256Digest.take(28)}…", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }

            AutomationModuleTool.CASCADE -> {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("law_cascade_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("FRCP 26/34/45/56 Litigation Cascade & .ics Export", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = cascadeMatter, onValueChange = { cascadeMatter = it }, label = { Text("Matter Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = cascadeTrigger, onValueChange = { cascadeTrigger = it }, label = { Text("Trigger Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = cascadeUsParty, onCheckedChange = { cascadeUsParty = it }, modifier = Modifier.minimumInteractiveComponentSize())
                            Text("U.S. Government / Officer Party (60-day Rule 12/FRAP 4)", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                cascadePacket = LegalAutomationToolsEngine.generateLitigationCascade(cascadeMatter, cascadeTrigger, cascadeUsParty)
                                onNotify("Generated 10-milestone litigation cascade & .ics calendar.")
                            },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("law_cascade_generate_btn"),
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate Cascade + .ics Calendar")
                        }
                        cascadePacket?.let { pkt ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("law_cascade_result"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${pkt.packetId} · ${pkt.milestones.size} Milestones", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.cyan)
                                    pkt.milestones.forEach { m ->
                                        Text("${m.dueDate}  ${m.code} — ${m.title} (${m.citation})${if (m.rolledWeekend) " *" else ""}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onCopyText(pkt.packetId, pkt.icsCalendarContent) }, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Copy .ics")
                                        }
                                        OutlinedButton(onClick = { onExportFile("${pkt.packetId}.ics", pkt.icsCalendarContent) }, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Export .ics")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AutomationModuleTool.PRIVILEGE -> {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("law_priv_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("FRCP 26(b)(5) Privilege Log & Bates QC", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = privAuthor, onValueChange = { privAuthor = it }, label = { Text("Author / Sender") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = privRecipients, onValueChange = { privRecipients = it }, label = { Text("Recipients") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PrivilegeBasis.entries.forEach { b ->
                                FilterChip(selected = privBasis == b, onClick = { privBasis = b }, label = { Text(b.code) }, modifier = Modifier.minimumInteractiveComponentSize())
                            }
                        }
                        OutlinedTextField(value = privDesc, onValueChange = { privDesc = it }, label = { Text("Privilege Description (non-boilerplate)") }, minLines = 2, modifier = Modifier.fillMaxWidth().testTag("law_priv_desc_input"))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    privEntries = LegalAutomationToolsEngine.addPrivilegeEntry(
                                        context = context,
                                        docDate = "",
                                        author = privAuthor,
                                        recipients = privRecipients,
                                        docType = "Email / Memo",
                                        basis = privBasis,
                                        description = privDesc,
                                    )
                                    onNotify("Logged Bates ${privEntries.first().batesBegin}.")
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("law_priv_add_btn"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Bates Entry")
                            }
                            OutlinedButton(
                                onClick = {
                                    val (csv, hash) = LegalAutomationToolsEngine.exportPrivilegeLogCsv(privEntries)
                                    onExportFile("privilege_log_${hash.take(8)}.csv", csv)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = "Export CSV", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                privEntries.take(8).forEach { e: PrivilegeLogEntry ->
                    val hasFlag = e.deficiencyFlag != null
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (hasFlag) brand.amber.copy(alpha = 0.6f) else brand.emerald.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("law_priv_item_${e.batesBegin}"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(if (hasFlag) Icons.Filled.Warning else Icons.Filled.CheckCircle, contentDescription = null, tint = if (hasFlag) brand.amber else brand.emerald, modifier = Modifier.size(15.dp))
                                Text("${e.batesBegin} · ${e.basis.code} · ${e.docDate}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(e.description, style = MaterialTheme.typography.bodySmall)
                            if (e.deficiencyFlag != null) {
                                Text(e.deficiencyFlag, style = MaterialTheme.typography.labelSmall, color = brand.amber)
                            }
                        }
                    }
                }
            }

            AutomationModuleTool.REDACTOR -> {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("law_redact_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("FRCP 5.2 PII & Redaction Scrubber", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = redactInput,
                            onValueChange = { redactInput = it },
                            label = { Text("Paste exhibit or filing text to scrub") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("law_redact_input"),
                        )
                        Button(
                            onClick = { redactResult = LegalAutomationToolsEngine.redactPiiFrcp52(redactInput) },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("law_redact_run_btn"),
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scrub PII & Hash Output")
                        }
                        redactResult?.let { res ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = brand.emeraldContainer.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().testTag("law_redact_result"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${res.totalRedactions} Redaction(s) Applied", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                                    Text(res.redactedText, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                    Text(res.compliantNotice, style = MaterialTheme.typography.labelSmall)
                                    OutlinedButton(onClick = { onCopyText("Redacted Text", res.redactedText) }, modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy Clean Redacted Text")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AutomationModuleTool.LEDES -> {
                val totalUsd = ledesEntries.sumOf { it.lineTotalUsd }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("law_ledes_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("LEDES 1998B Legal Billing & UTBMS Exporter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UtbmsTaskCode.entries.forEach { tc ->
                                FilterChip(selected = ledesTask == tc, onClick = { ledesTask = tc }, label = { Text(tc.code) }, modifier = Modifier.minimumInteractiveComponentSize())
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = ledesHours, onValueChange = { ledesHours = it }, label = { Text("Hours") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = ledesRate, onValueChange = { ledesRate = it }, label = { Text("Rate ($/hr)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = ledesDesc, onValueChange = { ledesDesc = it }, label = { Text("Task Narrative (${ledesTask.label})") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    ledesEntries = LegalAutomationToolsEngine.addLedesEntry(
                                        context = context,
                                        clientId = "ANIKA-001",
                                        matterId = "MATTER-01",
                                        timekeeperId = "TK-01",
                                        taskCode = ledesTask,
                                        hours = ledesHours.toDoubleOrNull() ?: 1.0,
                                        rateUsd = ledesRate.toDoubleOrNull() ?: 350.0,
                                        description = ledesDesc,
                                    )
                                    onNotify("Added LEDES line (${ledesTask.code}).")
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("law_ledes_add_btn"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Log Time")
                            }
                            OutlinedButton(
                                onClick = {
                                    val (txt, hash) = LegalAutomationToolsEngine.exportLedes1998B(ledesEntries)
                                    onExportFile("ledes_1998b_${hash.take(8)}.txt", txt)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("law_ledes_export_btn"),
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = "Export LEDES", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export")
                            }
                        }
                        Text(
                            "Total Logged: $${String.format(Locale.US, "%,.2f", totalUsd)} across ${ledesEntries.size} line(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                ledesEntries.take(6).forEach { e: LedesBillingEntry ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${e.taskCode.code} · ${e.description}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text("${e.entryDate} · ${e.hours}h @ $${String.format(Locale.US, "%.2f", e.rateUsd)}/hr", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                            }
                            Text("$${String.format(Locale.US, "%.2f", e.lineTotalUsd)}", style = MaterialTheme.typography.labelSmall, color = brand.emerald, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
