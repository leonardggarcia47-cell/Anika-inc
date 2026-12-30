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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ucc.ConstitutionalOfficialRulesEngine
import com.example.ucc.DiffLineKind
import com.example.ucc.OfficialBranch
import com.example.ucc.OfficialRule
import com.example.ucc.RedlineDiffLine
import com.example.ucc.RuleAuditFinding
import com.example.ucc.RuleDraft
import com.example.ucc.RuleLifecycleStatus
import com.example.ucc.RuleSeverity
import com.example.ucc.RuleValidationResult
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun OfficialRuleCard(
    rule: OfficialRule,
    finding: RuleAuditFinding,
    onEdit: () -> Unit,
    onClone: () -> Unit,
    onToggleRedline: () -> Unit,
    onRevert: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    showRedline: Boolean,
) {
    val brand = LocalAnikaBrandColors.current
    val sevColor = when (rule.severity) {
        RuleSeverity.CRITICAL -> MaterialTheme.colorScheme.error
        RuleSeverity.HIGH -> brand.amber
        RuleSeverity.STANDARD -> brand.cyan
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = 1.dp,
            color = if (rule.isCustom || rule.isModifiedFromBaseline) brand.amber.copy(alpha = 0.6f)
            else brand.cyan.copy(alpha = 0.35f),
        ),
        modifier = Modifier.fillMaxWidth().testTag("cor_rule_${rule.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = rule.code,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = brand.cyan,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (rule.isCustom) {
                        StatusChipBadge("CUSTOM", brand.emerald)
                    } else if (rule.isModifiedFromBaseline) {
                        StatusChipBadge("EDITED", brand.amber)
                    }
                    StatusChipBadge(rule.severity.label.uppercase(), sevColor)
                }
            }
            Text(rule.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = buildString {
                    append(rule.citation)
                    if (rule.implementingStatute.isNotBlank()) append(" · ${rule.implementingStatute}")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusChipBadge(rule.branch.shortLabel, MaterialTheme.colorScheme.onSurfaceVariant)
                StatusChipBadge(rule.status.label.uppercase(), MaterialTheme.colorScheme.onSurfaceVariant)
                if (finding != RuleAuditFinding.UNREVIEWED) {
                    val fColor = when (finding) {
                        RuleAuditFinding.COMPLIANT -> brand.emerald
                        RuleAuditFinding.VIOLATION_FLAGGED -> MaterialTheme.colorScheme.error
                        RuleAuditFinding.REVIEW_NEEDED -> brand.amber
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    StatusChipBadge(finding.label.uppercase(), fColor)
                }
            }
            Text("Rule: ${rule.requirement}", style = MaterialTheme.typography.bodySmall)
            Text(
                "Trigger: ${rule.violationTrigger}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Remedy: ${rule.accountabilityRemedy}",
                style = MaterialTheme.typography.labelSmall,
                color = brand.emerald,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cor_edit_${rule.id}"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                OutlinedButton(
                    onClick = onClone,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cor_clone_${rule.id}"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clone")
                }
                if (rule.isModifiedFromBaseline) {
                    OutlinedButton(
                        onClick = onToggleRedline,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cor_diff_${rule.id}"),
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (showRedline) "Hide Diff" else "Redline")
                    }
                }
                if (onRevert != null) {
                    OutlinedButton(
                        onClick = onRevert,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cor_revert_${rule.id}"),
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Revert")
                    }
                }
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cor_delete_${rule.id}"),
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
            }

            if (showRedline && rule.isModifiedFromBaseline) {
                val lines = ConstitutionalOfficialRulesEngine.computeRedlineDiff(rule)
                    .filter { it.kind != DiffLineKind.UNCHANGED }
                RedlineDiffBox(lines)
            }
        }
    }
}

@Composable
fun RedlineDiffBox(lines: List<RedlineDiffLine>) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().testTag("cor_redline_box"),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "REDLINE DIFF VS. BASELINE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = brand.amber,
            )
            if (lines.isEmpty()) {
                Text("Matches constitutional baseline.", style = MaterialTheme.typography.labelSmall)
            } else {
                lines.forEach { ln ->
                    val prefix = if (ln.kind == DiffLineKind.REMOVED) "- " else "+ "
                    val tint = if (ln.kind == DiffLineKind.REMOVED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        brand.emerald
                    }
                    Text(
                        text = "$prefix[${ln.field}] ${ln.text}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = tint,
                    )
                }
            }
        }
    }
}

@Composable
fun RuleEditorFormCard(
    draft: RuleDraft,
    editingRuleId: String?,
    isBaselineRule: Boolean,
    validation: RuleValidationResult?,
    onDraftChange: (RuleDraft) -> Unit,
    onSave: () -> Unit,
    onNewBlank: () -> Unit,
    onRevertBaseline: (() -> Unit)?,
    onCancel: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("cor_editor_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        editingRuleId == null -> "Create New Constitutional Rule"
                        isBaselineRule -> "Edit Baseline Rule (Preserves Redline)"
                        else -> "Edit Custom Rule"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = onNewBlank,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cor_editor_new_btn"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Blank")
                }
            }

            if (validation != null && validation.errors.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().testTag("cor_editor_errors"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        validation.errors.forEach { err ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                                Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            if (validation != null && validation.warnings.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.amberContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        validation.warnings.forEach { w ->
                            Text("Note: $w", style = MaterialTheme.typography.labelSmall, color = brand.amber)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.code,
                    onValueChange = { onDraftChange(draft.copy(code = it)) },
                    label = { Text("Rule Code") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f).testTag("cor_input_code"),
                )
                OutlinedTextField(
                    value = draft.citation,
                    onValueChange = { onDraftChange(draft.copy(citation = it)) },
                    label = { Text("Constitution Citation") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f).testTag("cor_input_citation"),
                )
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = { onDraftChange(draft.copy(title = it)) },
                label = { Text("Rule Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cor_input_title"),
            )

            OutlinedTextField(
                value = draft.implementingStatute,
                onValueChange = { onDraftChange(draft.copy(implementingStatute = it)) },
                label = { Text("Implementing Statute (optional, e.g., 5 U.S.C. § 3331)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cor_input_statute"),
            )

            Text("Branch / Scope", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OfficialBranch.entries.filter { it != OfficialBranch.ALL }.forEach { br ->
                    FilterChip(
                        selected = draft.branch == br,
                        onClick = { onDraftChange(draft.copy(branch = br)) },
                        label = { Text(br.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.cyanContainer,
                            selectedLabelColor = brand.cyan,
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }

            Text("Severity & Status", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RuleSeverity.entries.forEach { sev ->
                    FilterChip(
                        selected = draft.severity == sev,
                        onClick = { onDraftChange(draft.copy(severity = sev)) },
                        label = { Text(sev.label) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
                RuleLifecycleStatus.entries.forEach { st ->
                    FilterChip(
                        selected = draft.status == st,
                        onClick = { onDraftChange(draft.copy(status = st)) },
                        label = { Text(st.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.emeraldContainer,
                            selectedLabelColor = brand.emerald,
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }

            OutlinedTextField(
                value = draft.requirement,
                onValueChange = { onDraftChange(draft.copy(requirement = it)) },
                label = { Text("Constitutional Requirement") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("cor_input_requirement"),
            )
            OutlinedTextField(
                value = draft.violationTrigger,
                onValueChange = { onDraftChange(draft.copy(violationTrigger = it)) },
                label = { Text("Violation Trigger") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("cor_input_trigger"),
            )
            OutlinedTextField(
                value = draft.accountabilityRemedy,
                onValueChange = { onDraftChange(draft.copy(accountabilityRemedy = it)) },
                label = { Text("Accountability Remedy / Channel") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("cor_input_remedy"),
            )
            OutlinedTextField(
                value = draft.revisionNote,
                onValueChange = { onDraftChange(draft.copy(revisionNote = it)) },
                label = { Text("Revision Note (logged in SHA-256 chain)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cor_input_note"),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSave,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cor_save_rule_btn"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Rule")
                }
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(0.7f).minimumInteractiveComponentSize().testTag("cor_cancel_edit_btn"),
                ) {
                    Text("Cancel")
                }
            }
            if (onRevertBaseline != null) {
                OutlinedButton(
                    onClick = onRevertBaseline,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cor_editor_revert_btn"),
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Revert to Constitutional Baseline")
                }
            }
            if (validation?.isValid == true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp), tint = brand.emerald)
                    Text("Validation passed — saved to SHA-256 revision log.", style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                }
            }
        }
    }
}

@Composable
private fun StatusChipBadge(label: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}
