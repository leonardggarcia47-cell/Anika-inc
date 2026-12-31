package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.androidtools.AndroidDocumentExportHelper
import com.example.legalai.ChronologyEventEntry
import com.example.legalai.ConflictCheckResult
import com.example.legalai.ConflictSeverity
import com.example.legalai.EvidenceCustodyRecord
import com.example.legalai.EvidenceMediaType
import com.example.legalai.LegalPracticeToolsEngine
import com.example.legalai.LegalTimeCategory
import com.example.legalai.LegalTimeLogEntry
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

data class LegalPracticeUiState(
    val conflictQuery: String = "",
    val conflictResult: ConflictCheckResult? = null,
    val evdLabel: String = "",
    val evdCaseNo: String = "",
    val evdMediaType: EvidenceMediaType = EvidenceMediaType.ELECTRONIC_FILE,
    val evdCustodian: String = "",
    val evdLocation: String = "",
    val evdSeal: String = "",
    val evdFileHash: String = "",
    val evdNotes: String = "",
    val evidenceList: List<EvidenceCustodyRecord> = emptyList(),
    val evidenceChain: ChainVerificationSummary = ChainVerificationSummary(0, true, null, "", "Genesis intact."),
    val chrDate: String = "2026-01-15",
    val chrActor: String = "",
    val chrSummary: String = "",
    val chrExhibitRef: String = "",
    val chronology: List<ChronologyEventEntry> = emptyList(),
    val timeMatterId: String = "MATTER-01",
    val timeCategory: LegalTimeCategory = LegalTimeCategory.LEGAL_RESEARCH,
    val timeDesc: String = "",
    val timeMinutes: String = "30",
    val timeRate: String = "250",
    val timeProBono: Boolean = false,
    val timeEntries: List<LegalTimeLogEntry> = emptyList(),
)

fun LazyListScope.legalPracticeToolsItems(
    state: LegalPracticeUiState,
    onStateChange: (LegalPracticeUiState) -> Unit,
    onCopyText: (String, String) -> Unit,
    onExportChronologyToFacts: (String) -> Unit,
    onBanner: (String) -> Unit,
) {
    // 0. Notice Header
    item(key = "lpt_notice") {
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("legal_practice_tools_panel"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Legal Practice Tools (Rules 1.5, 1.7/1.9 & FRE 902(14))", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(LegalPracticeToolsEngine.NOTICE, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    // 1. Conflict-of-Interest Checker
    item(key = "lpt_conflict_card") {
        val context = LocalContext.current
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(20.dp))
                    Text("Conflict-of-Interest Screener (ABA Rules 1.7 / 1.9)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                OutlinedTextField(
                    value = state.conflictQuery,
                    onValueChange = { onStateChange(state.copy(conflictQuery = it)) },
                    label = { Text("Party, Entity, or Opposing Counsel Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_lpt_conflict_query"),
                )
                Button(
                    onClick = {
                        val res = LegalPracticeToolsEngine.runConflictCheck(context, state.conflictQuery)
                        onStateChange(state.copy(conflictResult = res))
                        onBanner("Conflict check: ${res.severity.label} (${res.matches.size} match(es) across ${res.totalRecordsScanned} fields).")
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_lpt_run_conflict"),
                ) {
                    Text("Run Conflict Check Across App Records")
                }
                state.conflictResult?.let { res ->
                    val accent = when (res.severity) {
                        ConflictSeverity.CLEAR -> brand.emerald
                        ConflictSeverity.POTENTIAL_CONFLICT -> brand.cyan
                        ConflictSeverity.DIRECT_MATCH -> MaterialTheme.colorScheme.error
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("card_lpt_conflict_result"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    if (res.severity == ConflictSeverity.CLEAR) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                    contentDescription = res.severity.label,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(res.severity.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
                            }
                            Text(res.guidance, style = MaterialTheme.typography.labelSmall)
                            res.matches.take(6).forEach { m ->
                                Text("• [${m.sourceModule}] ${m.recordId} (${m.matchedField}): ${m.matchedText}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        }
    }

    // 2. FRE 902(14) Evidence & Chain of Custody
    item(key = "lpt_evidence_form") {
        val context = LocalContext.current
        val brand = LocalAnikaBrandColors.current
        val fileHashLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val hash = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        LegalPracticeToolsEngine.sha256OfBytes(stream.readBytes())
                    }
                }.getOrNull()
                if (!hash.isNullOrBlank()) {
                    onStateChange(state.copy(evdFileHash = hash))
                    onBanner("Computed FRE 902(14) SHA-256 hash from selected file.")
                } else {
                    onBanner("Could not read selected file bytes.")
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(20.dp))
                    Text("Evidence & Chain-of-Custody Log (FRE 901 / 902(14))", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EvidenceMediaType.entries.forEach { mt ->
                        FilterChip(
                            selected = state.evdMediaType == mt,
                            onClick = { onStateChange(state.copy(evdMediaType = mt)) },
                            label = { Text(mt.label) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                OutlinedTextField(value = state.evdLabel, onValueChange = { onStateChange(state.copy(evdLabel = it)) }, label = { Text("Evidence Item Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("input_lpt_evd_label"))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = state.evdCaseNo, onValueChange = { onStateChange(state.copy(evdCaseNo = it)) }, label = { Text("Case No.") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = state.evdSeal, onValueChange = { onStateChange(state.copy(evdSeal = it)) }, label = { Text("Seal #") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = state.evdCustodian, onValueChange = { onStateChange(state.copy(evdCustodian = it)) }, label = { Text("Custodian") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = state.evdLocation, onValueChange = { onStateChange(state.copy(evdLocation = it)) }, label = { Text("Location") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = state.evdFileHash, onValueChange = { onStateChange(state.copy(evdFileHash = it)) }, label = { Text("File SHA-256 Hash (auto if blank)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { runCatching { fileHashLauncher.launch(arrayOf("*/*")) } },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_lpt_hash_file"),
                ) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Pick File to Compute Real SHA-256 (SAF)", modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedTextField(value = state.evdNotes, onValueChange = { onStateChange(state.copy(evdNotes = it)) }, label = { Text("Transfer / Custody Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val (rec, updated) = LegalPracticeToolsEngine.addEvidenceRecord(
                            context = context,
                            itemLabel = state.evdLabel,
                            caseNumber = state.evdCaseNo,
                            mediaType = state.evdMediaType,
                            custodian = state.evdCustodian,
                            collectedLocation = state.evdLocation,
                            fileSha256 = state.evdFileHash,
                            sealNumber = state.evdSeal,
                            custodyNotes = state.evdNotes,
                        )
                        val chain = LegalPracticeToolsEngine.verifyEvidenceChain(context)
                        onStateChange(state.copy(evidenceList = updated, evidenceChain = chain, evdLabel = "", evdFileHash = "", evdNotes = ""))
                        onBanner("Logged evidence ${rec.evidenceId} in SHA-256 custody chain.")
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_lpt_add_evidence"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Log Evidence Item", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }

    item(key = "lpt_evidence_chain") {
        val context = LocalContext.current
        val brand = LocalAnikaBrandColors.current
        val accent = if (state.evidenceChain.isIntact) brand.emerald else MaterialTheme.colorScheme.error
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(if (state.evidenceChain.isIntact) Icons.Filled.VerifiedUser else Icons.Filled.ErrorOutline, contentDescription = "Evidence chain status", tint = accent, modifier = Modifier.size(18.dp))
                    Text(state.evidenceChain.message, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = accent)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val chain = LegalPracticeToolsEngine.verifyEvidenceChain(context)
                            onStateChange(state.copy(evidenceChain = chain))
                            onBanner(chain.message)
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Verify", modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            val doc = LegalPracticeToolsEngine.formatEvidenceLogDocument(state.evidenceList, state.evdCaseNo)
                            val ok = AndroidDocumentExportHelper.printOrSavePdf(context, "Evidence_Custody_Log", "Evidence & Chain of Custody Log", doc, state.evidenceChain.headHash)
                            onBanner(if (ok) "Opened Save-as-PDF for Evidence Log." else "Print framework unavailable.")
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("PDF Log", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }

    // 3. Fact & Witness Chronology Timeline
    item(key = "lpt_chronology_form") {
        val context = LocalContext.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("Witness & Fact Chronology Builder (${state.chronology.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = state.chrDate, onValueChange = { onStateChange(state.copy(chrDate = it)) }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = state.chrActor, onValueChange = { onStateChange(state.copy(chrActor = it)) }, label = { Text("Witness / Actor") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = state.chrSummary, onValueChange = { onStateChange(state.copy(chrSummary = it)) }, label = { Text("Fact / Event Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = state.chrExhibitRef, onValueChange = { onStateChange(state.copy(chrExhibitRef = it)) }, label = { Text("Exhibit / Evidence Ref (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val updated = LegalPracticeToolsEngine.addChronologyEvent(context, state.chrDate, state.chrActor, state.chrSummary, state.chrExhibitRef)
                            onStateChange(state.copy(chronology = updated, chrSummary = "", chrExhibitRef = ""))
                            onBanner("Added chronological event (${updated.size} total, sorted by date).")
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_lpt_add_chronology"),
                    ) {
                        Text("Add Event")
                    }
                    OutlinedButton(
                        onClick = {
                            val text = LegalPracticeToolsEngine.formatChronologyText(state.chronology)
                            onExportChronologyToFacts(text)
                            onBanner("Sent chronology into Filing Tools factual summary.")
                        },
                        enabled = state.chronology.isNotEmpty(),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                        Text("Send to Filing")
                    }
                }
            }
        }
    }

    // 4. ABA Rule 1.5 / Op. 512 Legal Time & Fee Log
    item(key = "lpt_time_log_card") {
        val context = LocalContext.current
        val brand = LocalAnikaBrandColors.current
        val summary = LegalPracticeToolsEngine.summarizeTimeLog(state.timeEntries)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(20.dp))
                    Text("Time & Fee Log (ABA Rule 1.5 / Op. 512)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text(
                    String.format(Locale.US, "Total: %.2f hrs · Billable: $%,.2f · Pro Bono: %.2f hrs · AI Review Entries: %d", summary.totalHours, summary.billableUsd, summary.proBonoMinutes / 60.0, summary.aiVerificationCount),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = brand.emerald,
                )
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegalTimeCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = state.timeCategory == cat,
                            onClick = { onStateChange(state.copy(timeCategory = cat)) },
                            label = { Text(cat.label) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = state.timeMatterId, onValueChange = { onStateChange(state.copy(timeMatterId = it)) }, label = { Text("Matter") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = state.timeMinutes, onValueChange = { onStateChange(state.copy(timeMinutes = it.filter { c -> c.isDigit() }.take(4))) }, label = { Text("Mins") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.6f))
                    OutlinedTextField(value = state.timeRate, onValueChange = { onStateChange(state.copy(timeRate = it)) }, label = { Text("$/hr") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(0.7f))
                }
                OutlinedTextField(value = state.timeDesc, onValueChange = { onStateChange(state.copy(timeDesc = it)) }, label = { Text("Work Description (actual time only)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                PracticeCheckbox("Pro Bono (non-billable)", state.timeProBono) { onStateChange(state.copy(timeProBono = it)) }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val updated = LegalPracticeToolsEngine.addTimeEntry(
                                context = context,
                                matterId = state.timeMatterId,
                                category = state.timeCategory,
                                description = state.timeDesc,
                                minutes = state.timeMinutes.toIntOrNull() ?: 15,
                                hourlyRateUsd = state.timeRate.toDoubleOrNull() ?: 0.0,
                                isProBono = state.timeProBono,
                            )
                            onStateChange(state.copy(timeEntries = updated, timeDesc = ""))
                            onBanner("Logged ${state.timeMinutes}m under ${state.timeCategory.label}.")
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_lpt_add_time"),
                    ) {
                        Text("Log Time")
                    }
                    OutlinedButton(
                        onClick = {
                            val text = LegalPracticeToolsEngine.formatTimeStatement(state.timeEntries)
                            onCopyText("Legal Time Statement", text)
                            onBanner("Copied Rule 1.5 / Op. 512 fee statement.")
                        },
                        enabled = state.timeEntries.isNotEmpty(),
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Copy Statement", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }

    // 5. Federal Statute of Limitations Quick Reference
    item(key = "lpt_sol_header") {
        Text("Federal Limitation & Preservation Reference (verify state tolling)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
    }
    items(LegalPracticeToolsEngine.statuteReferenceList, key = { "lpt_sol_${it.claimArea}" }) { ref ->
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${ref.claimArea} — ${ref.windowLabel}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = brand.cyan)
                Text(ref.authority, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                Text(ref.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PracticeCheckbox(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp))
    }
}
