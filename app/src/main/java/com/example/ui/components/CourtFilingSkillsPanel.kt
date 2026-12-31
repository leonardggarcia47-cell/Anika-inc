package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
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
import com.example.androidtools.AndroidDocumentExportHelper
import com.example.legalai.CitationVerificationStatus
import com.example.legalai.CourtFilingSkillsEngine
import com.example.legalai.DeadlineCalculationResult
import com.example.legalai.DeadlineRulePreset
import com.example.legalai.ExtractedCitationResult
import com.example.legalai.PiiScanReport
import com.example.legalai.PiiSeverity
import com.example.legalai.StructuredFilingReview
import com.example.permissionsbridge.AiWritePermissionInput
import com.example.permissionsbridge.AiWritePermissionsEngine
import com.example.permissionsbridge.AiWriteScope
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CourtFilingSkillsPanel(
    initialDraftText: String,
    caseNumber: String,
    courtName: String,
    filerName: String,
    opposingParty: String,
    onCopyText: (String, String) -> Unit,
    onBanner: (String) -> Unit,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    val todayIso = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    // 1. Deadline Calculator state
    var triggerDate by remember { mutableStateOf(todayIso) }
    var selectedPreset by remember { mutableStateOf(DeadlineRulePreset.CIVIL_APPEAL) }
    var deadlineResult by remember { mutableStateOf<DeadlineCalculationResult?>(null) }
    var deadlineError by remember { mutableStateOf<String?>(null) }

    // 2. PII Redaction & Citation Verifier state
    var scanInput by remember {
        mutableStateOf(
            initialDraftText.ifBlank {
                "Pursuant to 42 U.S.C. § 1983, Graham v. Connor, 490 U.S. 386, and FRCP Rule 8, Plaintiff submits this outline. Verify contact counsel@example.org before filing."
            },
        )
    }
    var piiReport by remember { mutableStateOf<PiiScanReport?>(null) }
    var citeResults by remember { mutableStateOf<List<ExtractedCitationResult>>(emptyList()) }

    // 3. Exhibit Index state
    var exhibitLines by remember { mutableStateOf("Sworn Declaration of Movant\nTimeline & Public Records Log\nExecuted Writing Permission / Contract") }
    var exhibitOutput by remember { mutableStateOf("") }

    // 4. AI Structured Filing Review state
    var aiReviewLoading by remember { mutableStateOf(false) }
    var aiReview by remember { mutableStateOf<StructuredFilingReview?>(null) }
    var aiReviewError by remember { mutableStateOf<String?>(null) }
    var aiGate by remember {
        mutableStateOf(AiWritePermissionsEngine.checkAiWriteGate(context, AiWriteScope.STRUCTURED_FILING_REVIEW))
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // --- 1. FRCP Rule 6(a) Deadline Calculator ---
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(20.dp))
                    Text("FRCP Rule 6(a) Court Deadline Calculator", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeadlineRulePreset.entries.forEach { p ->
                        FilterChip(
                            selected = selectedPreset == p,
                            onClick = { selectedPreset = p },
                            label = { Text(p.label) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                Text(selectedPreset.citation, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = brand.cyan)
                OutlinedTextField(
                    value = triggerDate,
                    onValueChange = { triggerDate = it },
                    label = { Text("Trigger / Service Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_cfs_trigger_date"),
                )
                Button(
                    onClick = {
                        CourtFilingSkillsEngine.computeFederalDeadline(triggerDate, selectedPreset)
                            .onSuccess { res ->
                                deadlineResult = res
                                deadlineError = null
                                onBanner("Computed due date: ${res.finalDueDateIso} (${res.preset.label}).")
                            }
                            .onFailure { err ->
                                deadlineError = err.message
                                deadlineResult = null
                            }
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_cfs_calc_deadline"),
                ) {
                    Text("Compute Rule 6(a) Deadline")
                }
                deadlineError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                deadlineResult?.let { res ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = brand.emeraldContainer,
                        modifier = Modifier.fillMaxWidth().testTag("card_cfs_deadline_result"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Due Date: ${res.finalDueDateIso}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = brand.emerald)
                            Text(res.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val calIntent = AndroidDocumentExportHelper.createDeadlineCalendarIntent(
                                            title = "Court Deadline: ${res.preset.label}",
                                            description = "${res.explanation}\nCase: ${caseNumber.ifBlank { "TBD" }}",
                                            dueEpochMs = res.finalDueEpochMs,
                                        )
                                        val started = runCatching { context.startActivity(calIntent) }.isSuccess
                                        onBanner(if (started) "Opened Google Calendar event draft." else "No Calendar app available on device.")
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_cfs_add_calendar"),
                                ) {
                                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Add to Calendar", modifier = Modifier.padding(start = 6.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        onCopyText("Court Deadline", res.explanation)
                                        onBanner("Copied deadline calculation.")
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text("Copy")
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 2. FRCP Rule 5.2 PII Redaction & Citation Cross-Verifier ---
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(20.dp))
                    Text("Rule 5.2 PII Redaction & Citation Verifier", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                OutlinedTextField(
                    value = scanInput,
                    onValueChange = { scanInput = it },
                    label = { Text("Paste Filing Text to Scan for PII & Legal Citations") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("input_cfs_scan_text"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val r = CourtFilingSkillsEngine.scanAndRedactPii(scanInput)
                            piiReport = r
                            onBanner("FRCP 5.2 scan: ${r.severity.label} (${r.totalFindings} finding(s)).")
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_cfs_scan_pii"),
                    ) {
                        Text("Scan PII")
                    }
                    OutlinedButton(
                        onClick = {
                            val cites = CourtFilingSkillsEngine.verifyCitationsInText(scanInput)
                            citeResults = cites
                            val ok = cites.count { it.status == CitationVerificationStatus.VERIFIED_BUILTIN }
                            onBanner("Found ${cites.size} citation(s) ($ok verified in built-in SCOTUS library).")
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_cfs_verify_cites"),
                    ) {
                        Text("Verify Citations")
                    }
                }
                piiReport?.let { rep ->
                    val accent = when (rep.severity) {
                        PiiSeverity.CLEAN -> brand.emerald
                        PiiSeverity.WARNING -> brand.cyan
                        PiiSeverity.HIGH_RISK -> MaterialTheme.colorScheme.error
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("card_cfs_pii_report"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(rep.severity.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
                            rep.findings.forEach { f ->
                                Text("• ${f.category} (${f.matchCount}) — ${f.ruleCitation} → ${f.sampleMasked}", style = MaterialTheme.typography.labelSmall)
                            }
                            if (rep.totalFindings > 0) {
                                OutlinedButton(
                                    onClick = {
                                        scanInput = rep.redactedText
                                        onBanner("Applied FRCP 5.2 / Rule 1.6 redactions to text buffer.")
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_cfs_apply_redaction"),
                                ) {
                                    Text("Apply Redactions Now")
                                }
                            }
                        }
                    }
                }
                if (citeResults.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        citeResults.forEach { c ->
                            val color = when (c.status) {
                                CitationVerificationStatus.VERIFIED_BUILTIN -> brand.emerald
                                CitationVerificationStatus.FORMAT_VALID_STATUTE_RULE -> brand.cyan
                                CitationVerificationStatus.UNVERIFIED_EXTERNAL -> MaterialTheme.colorScheme.error
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (c.status == CitationVerificationStatus.UNVERIFIED_EXTERNAL) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                                    contentDescription = c.status.label,
                                    tint = color,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text("${c.citationText} — ${c.matchedLabel}", style = MaterialTheme.typography.labelSmall, color = color)
                            }
                        }
                    }
                }
            }
        }

        // --- 3. AI Structured Filing Readiness Review (Permission-Gated) ---
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, (if (aiGate.allowed) brand.emerald else MaterialTheme.colorScheme.error).copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(20.dp))
                    Text("AI Structured Filing Review (ABA Op. 512 Gated)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text(aiGate.reason, style = MaterialTheme.typography.labelSmall, color = if (aiGate.allowed) brand.emerald else MaterialTheme.colorScheme.error)
                if (!aiGate.allowed) {
                    OutlinedButton(
                        onClick = {
                            val (grant, _) = AiWritePermissionsEngine.createAiWritePermission(
                                context = context,
                                input = AiWritePermissionInput(
                                    authorizedUserOrRole = filerName.ifBlank { "Supervising Attorney / Legal Desk" },
                                    matterId = caseNumber.ifBlank { "DRAFT-REVIEW" },
                                    scopes = AiWriteScope.entries.toSet(),
                                    autoRedactPiiBeforeAi = true,
                                    humanAttorneyReviewRequired = true,
                                    noAutoCourtFilingLock = true,
                                    zeroUnverifiedCitationCheck = true,
                                    clientConsentAcknowledged = true,
                                    modelRetentionNoticeRead = true,
                                ),
                            )
                            aiGate = AiWritePermissionsEngine.checkAiWriteGate(context, AiWriteScope.STRUCTURED_FILING_REVIEW)
                            onBanner("Issued ABA Op. 512 AI Write Grant ${grant.grantId} (auto-redaction & human review locked).")
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_cfs_quick_grant_ai"),
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Quick Grant Scoped AI Write Permission", modifier = Modifier.padding(start = 6.dp))
                    }
                }
                Button(
                    onClick = {
                        if (aiReviewLoading) return@Button
                        aiReviewLoading = true
                        aiReviewError = null
                        aiReview = null
                        scope.launch {
                            CourtFilingSkillsEngine.runStructuredFilingReview(
                                context = context,
                                draftTitle = caseNumber.ifBlank { "Court Filing Draft" },
                                draftText = scanInput,
                            ).onSuccess { res ->
                                aiReview = res
                                aiReviewLoading = false
                                onBanner("Structured review complete (${res.readinessScore}/100 via ${res.modelUsed}).")
                            }.onFailure { err ->
                                aiReviewError = err.message ?: "Structured review failed."
                                aiReviewLoading = false
                            }
                        }
                    },
                    enabled = !aiReviewLoading && aiGate.allowed,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_cfs_run_ai_review"),
                ) {
                    if (aiReviewLoading) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Text(if (aiReviewLoading) "Reviewing Draft with Gemini…" else "Run Structured JSON Filing Review", modifier = Modifier.padding(start = 8.dp))
                }
                aiReviewError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                aiReview?.let { rev ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Readiness: ${rev.readinessScore}/100 · ${rev.modelUsed} · Grant ${rev.grantIdUsed}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = brand.emerald)
                            Text(rev.summaryAssessment, style = MaterialTheme.typography.bodySmall)
                            if (rev.missingElements.isNotEmpty()) {
                                Text("Missing: ${rev.missingElements.joinToString("; ")}", style = MaterialTheme.typography.labelSmall)
                            }
                            if (rev.citationAlerts.isNotEmpty()) {
                                Text("Citation Alerts: ${rev.citationAlerts.joinToString("; ")}", style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                            }
                            if (rev.redactionWarnings.isNotEmpty()) {
                                Text("Redaction Notes: ${rev.redactionWarnings.joinToString("; ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                            Text("Next Step: ${rev.recommendedNextSkill}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // --- 4. Exhibit Index & Certificate of Service + PDF Print ---
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Exhibit Index & Certificate of Service (PDF Ready)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                OutlinedTextField(
                    value = exhibitLines,
                    onValueChange = { exhibitLines = it },
                    label = { Text("One Exhibit Title per Line") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        val (items, doc) = CourtFilingSkillsEngine.buildExhibitIndexAndService(
                            caseNumber = caseNumber,
                            courtName = courtName,
                            filerName = filerName,
                            opposingParty = opposingParty,
                            exhibitTitles = exhibitLines.lines(),
                        )
                        exhibitOutput = doc
                        onBanner("Built Exhibit Index for ${items.size} exhibit(s) with SHA-256 checksums.")
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_cfs_build_exhibits"),
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Generate Exhibit Index & Service Block", modifier = Modifier.padding(start = 6.dp))
                }
                if (exhibitOutput.isNotBlank()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onCopyText("Exhibit Index", exhibitOutput)
                                onBanner("Copied exhibit index & certificate of service.")
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Copy", modifier = Modifier.padding(start = 6.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                val ok = AndroidDocumentExportHelper.printOrSavePdf(
                                    context = context,
                                    jobName = "Exhibit_Index_${caseNumber.ifBlank { "Draft" }}",
                                    title = "Exhibit Index & Certificate of Service",
                                    bodyText = exhibitOutput,
                                )
                                onBanner(if (ok) "Opened Android Print / Save-as-PDF dialog." else "Print framework unavailable.")
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_cfs_print_exhibits"),
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Print / PDF", modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    Text(exhibitOutput, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}
