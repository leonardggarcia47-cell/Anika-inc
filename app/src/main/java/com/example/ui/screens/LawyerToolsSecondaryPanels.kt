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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import com.example.ucc.ComputedLegalDeadline
import com.example.ucc.ConflictMatterEntry
import com.example.ucc.ConflictScreeningReport
import com.example.ucc.DraftedLegalInstrument
import com.example.ucc.LawyerToolsAndConnectionsEngine
import com.example.ucc.LegalDocumentTemplate
import com.example.ucc.LegalRuleDeadlineType
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun CourtDeadlinesPanel(
    savedDeadlines: List<ComputedLegalDeadline>,
    onSaveDeadline: (ComputedLegalDeadline) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var matterTitle by remember { mutableStateOf("Anika Inc. v. Counterparty — Motion Practice") }
    var triggerDate by remember { mutableStateOf("2026-12-30") }
    var selectedRule by remember { mutableStateOf(LegalRuleDeadlineType.FRCP_12_ANSWER) }
    var addMailDays by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("law_deadline_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("FRCP, Appellate & FOIA Deadline Calculator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = matterTitle,
                    onValueChange = { matterTitle = it },
                    label = { Text("Case / Matter Reference") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("law_dl_matter_input"),
                )
                OutlinedTextField(
                    value = triggerDate,
                    onValueChange = { triggerDate = it },
                    label = { Text("Trigger / Service Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("law_dl_date_input"),
                )
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LegalRuleDeadlineType.entries.forEach { rt ->
                        FilterChip(
                            selected = selectedRule == rt,
                            onClick = { selectedRule = rt },
                            label = { Text("${rt.label} (${rt.countValue}d)") },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("law_dl_rule_${rt.name}"),
                        )
                    }
                }
                if (selectedRule.supportsFrcp6dMailAdd) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = addMailDays,
                            onCheckedChange = { addMailDays = it },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                        Text("Apply FRCP Rule 6(d) (+3 days for mail service)", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Button(
                    onClick = {
                        val computed = LawyerToolsAndConnectionsEngine.computeCourtDeadline(
                            matterTitle = matterTitle,
                            ruleType = selectedRule,
                            triggerDateIso = triggerDate,
                            addFrcp6dMailDays = addMailDays,
                        )
                        onSaveDeadline(computed)
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("law_dl_compute_btn"),
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Compute & Save Court Deadline")
                }
            }
        }

        savedDeadlines.forEach { dl ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("law_dl_item_${dl.id}"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${dl.matterTitle} — DUE ${dl.dueDate}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                    Text("${dl.ruleType.label} (${dl.ruleType.citation})", style = MaterialTheme.typography.labelSmall)
                    Text("Trigger: ${dl.triggerDate}${if (dl.appliedMailDays > 0) " · +3d Rule 6(d)" else ""}${if (dl.rolledWeekendNotice) " · Rolled to business day (Rule 6(a)(1)(C))" else ""}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
fun ConflictCheckPanel(
    matters: List<ConflictMatterEntry>,
    onAddMatter: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var searchParty by remember { mutableStateOf("") }
    var lastReport by remember { mutableStateOf<ConflictScreeningReport?>(null) }

    var showAdd by remember { mutableStateOf(false) }
    var matterName by remember { mutableStateOf("") }
    var clientName by remember { mutableStateOf("Anika Incorporated") }
    var adverseParties by remember { mutableStateOf("") }
    var opposingCounsel by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("law_conflict_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Client / Adverse Party Conflict Check", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = searchParty,
                    onValueChange = { searchParty = it },
                    label = { Text("Screen Party, Entity, or Opposing Counsel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("law_conflict_query_input"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            lastReport = LawyerToolsAndConnectionsEngine.runConflictScreen(searchParty, matters)
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("law_conflict_screen_btn"),
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run Conflict Check")
                    }
                    OutlinedButton(
                        onClick = { showAdd = !showAdd },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("law_conflict_add_toggle_btn"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add matter", modifier = Modifier.size(16.dp))
                    }
                }

                lastReport?.let { rep ->
                    val cleared = rep.status == "CLEARED_NO_MATCH"
                    val tone = if (cleared) brand.emerald else brand.amber
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tone.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, tone.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("law_conflict_report"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${rep.status} (${rep.checkedMatterCount} matter(s) checked)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = tone)
                            if (rep.matchedMatters.isNotEmpty()) {
                                Text("Matches: ${rep.matchedMatters.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text("SHA-256: ${rep.sha256Digest}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                if (showAdd) {
                    OutlinedTextField(value = matterName, onValueChange = { matterName = it }, label = { Text("Matter Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("law_matter_name_input"))
                    OutlinedTextField(value = clientName, onValueChange = { clientName = it }, label = { Text("Client Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = adverseParties, onValueChange = { adverseParties = it }, label = { Text("Adverse Parties (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("law_matter_adverse_input"))
                    OutlinedTextField(value = opposingCounsel, onValueChange = { opposingCounsel = it }, label = { Text("Opposing Counsel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (matterName.isNotBlank()) {
                                onAddMatter(matterName, clientName, adverseParties, opposingCounsel)
                                matterName = ""
                                adverseParties = ""
                                opposingCounsel = ""
                                showAdd = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("law_matter_save_btn"),
                    ) {
                        Text("Save Matter to Conflict Index")
                    }
                }
            }
        }

        matters.forEach { m ->
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${m.matterName} · Client: ${m.clientName}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text("Adverse: ${m.adverseParties.joinToString(", ").ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun LegalFilingDrafterPanel(
    initialSubject: String,
    initialFacts: String,
    savedDrafts: List<DraftedLegalInstrument>,
    onSaveDraft: (DraftedLegalInstrument) -> Unit,
    onCopyText: (String, String) -> Unit,
    onExportDraftText: (DraftedLegalInstrument) -> Unit,
    onShareDraft: (DraftedLegalInstrument) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var template by remember { mutableStateOf(LegalDocumentTemplate.PRE_SUIT_DEMAND) }
    var captionOrSubject by remember(initialSubject) { mutableStateOf(initialSubject) }
    var recipientOrCourt by remember { mutableStateOf("U.S. District Court / Agency General Counsel") }
    var factsAndRelief by remember(initialFacts) { mutableStateOf(initialFacts) }
    var previewDraft by remember { mutableStateOf<DraftedLegalInstrument?>(null) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("law_drafter_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Legal Instrument, Motion & Demand Drafter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LegalDocumentTemplate.entries.forEach { tmpl ->
                        FilterChip(
                            selected = template == tmpl,
                            onClick = { template = tmpl },
                            label = { Text(tmpl.label) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                OutlinedTextField(value = captionOrSubject, onValueChange = { captionOrSubject = it }, label = { Text("Case Caption / Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("law_draft_caption_input"))
                OutlinedTextField(value = recipientOrCourt, onValueChange = { recipientOrCourt = it }, label = { Text("Court / Recipient / Opposing Counsel") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = factsAndRelief, onValueChange = { factsAndRelief = it }, label = { Text("Facts, Citations & Requested Relief") }, minLines = 3, modifier = Modifier.fillMaxWidth().testTag("law_draft_facts_input"))
                Button(
                    onClick = {
                        val doc = LawyerToolsAndConnectionsEngine.draftLegalInstrument(
                            template = template,
                            captionOrSubject = captionOrSubject,
                            recipientOrCourt = recipientOrCourt,
                            factsAndRelief = factsAndRelief,
                        )
                        previewDraft = doc
                        onSaveDraft(doc)
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("law_draft_generate_btn"),
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Draft & Save SHA-256 Instrument")
                }

                previewDraft?.let { doc ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = brand.emeraldContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("law_draft_preview"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${doc.id} · ${doc.template.label}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                            Text(doc.bodyText.take(360) + "…", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onCopyText(doc.id, doc.bodyText) }, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                                OutlinedButton(onClick = { onExportDraftText(doc) }, modifier = Modifier.weight(1f).minimumInteractiveComponentSize()) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Save")
                                }
                                OutlinedButton(onClick = { onShareDraft(doc) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share draft", modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        savedDrafts.take(5).forEach { doc ->
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${doc.id} · ${doc.template.label}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(doc.captionOrSubject, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { onCopyText(doc.id, doc.bodyText) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${doc.id}", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
