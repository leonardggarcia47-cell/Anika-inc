package com.example.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.androidtools.AndroidDocumentExportHelper
import com.example.permissionsbridge.AiExecutionAuditEvent
import com.example.permissionsbridge.AiGrantStatus
import com.example.permissionsbridge.AiWritePermissionInput
import com.example.permissionsbridge.AiWritePermissionRecord
import com.example.permissionsbridge.AiWritePermissionsEngine
import com.example.permissionsbridge.AiWriteScope
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.ui.theme.LocalAnikaBrandColors

data class AiWritePermsUiState(
    val authorizedRole: String = "Supervising Attorney / Legal Desk",
    val matterId: String = "ANIKA-LEGAL-OPS",
    val validityDays: String = "90",
    val selectedScopes: Set<AiWriteScope> = AiWriteScope.entries.toSet(),
    val autoRedact: Boolean = true,
    val humanReview: Boolean = true,
    val noAutoFile: Boolean = true,
    val citeCheck: Boolean = true,
    val clientConsent: Boolean = true,
    val retentionRead: Boolean = true,
    val grants: List<AiWritePermissionRecord> = emptyList(),
    val auditEvents: List<AiExecutionAuditEvent> = emptyList(),
    val chainSummary: ChainVerificationSummary = ChainVerificationSummary(0, true, null, "", "Genesis intact."),
)

fun LazyListScope.aiWritePermissionsItems(
    state: AiWritePermsUiState,
    onStateChange: (AiWritePermsUiState) -> Unit,
    onCopyText: (String, String) -> Unit,
    onBanner: (String) -> Unit,
) {
    item(key = "ai_perm_header") {
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("ai_write_permissions_panel"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(20.dp))
                    Text("AI Write Permissions (ABA Formal Op. 512)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text(AiWritePermissionsEngine.NOTICE, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AiWritePermissionsEngine.abaOp512Matrix.forEach { r ->
                    Text("• ${r.ruleNumber} (${r.duty}): ${r.controlInApp}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }

    item(key = "ai_perm_form_fields") {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Issue Scoped AI Write Authorization", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                OutlinedTextField(
                    value = state.authorizedRole,
                    onValueChange = { onStateChange(state.copy(authorizedRole = it)) },
                    label = { Text("Authorized Counsel / Role") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.matterId,
                        onValueChange = { onStateChange(state.copy(matterId = it)) },
                        label = { Text("Matter / Docket Scope") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f),
                    )
                    OutlinedTextField(
                        value = state.validityDays,
                        onValueChange = { onStateChange(state.copy(validityDays = it.filter { c -> c.isDigit() }.take(3))) },
                        label = { Text("Days") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f),
                    )
                }
                Text("Select AI Write Scopes (${state.selectedScopes.size}/${AiWriteScope.entries.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiWriteScope.entries.forEach { scope ->
                        val active = scope in state.selectedScopes
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = if (active && state.selectedScopes.size > 1) state.selectedScopes - scope else state.selectedScopes + scope
                                onStateChange(state.copy(selectedScopes = next))
                            },
                            label = { Text(scope.label) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("chip_ai_scope_${scope.name.lowercase()}"),
                        )
                    }
                }
            }
        }
    }

    item(key = "ai_perm_guards") {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AiGuardCheckbox("Auto-redact FRCP 5.2 PII before cloud AI calls (Rule 1.6)", state.autoRedact) {
                    onStateChange(state.copy(autoRedact = it))
                }
                AiGuardCheckbox("Require licensed attorney review before reliance (Rules 5.1/5.3)", state.humanReview) {
                    onStateChange(state.copy(humanReview = it))
                }
                AiGuardCheckbox("Lock out autonomous court / CM-ECF filing (Rule 3.3)", state.noAutoFile) {
                    onStateChange(state.copy(noAutoFile = it))
                }
                AiGuardCheckbox("Cross-check citations against built-in case library", state.citeCheck) {
                    onStateChange(state.copy(citeCheck = it))
                }
                AiGuardCheckbox("Client informed consent documented (Rule 1.4 / Op. 512)", state.clientConsent) {
                    onStateChange(state.copy(clientConsent = it))
                }
                AiGuardCheckbox("Cloud AI retention & App Check notice reviewed", state.retentionRead) {
                    onStateChange(state.copy(retentionRead = it))
                }
            }
        }
    }

    item(key = "ai_perm_create_btn") {
        val context = LocalContext.current
        Button(
            onClick = {
                val (rec, updated) = AiWritePermissionsEngine.createAiWritePermission(
                    context = context,
                    input = AiWritePermissionInput(
                        authorizedUserOrRole = state.authorizedRole,
                        matterId = state.matterId,
                        scopes = state.selectedScopes,
                        autoRedactPiiBeforeAi = state.autoRedact,
                        humanAttorneyReviewRequired = state.humanReview,
                        noAutoCourtFilingLock = state.noAutoFile,
                        zeroUnverifiedCitationCheck = state.citeCheck,
                        clientConsentAcknowledged = state.clientConsent,
                        modelRetentionNoticeRead = state.retentionRead,
                        validityDays = state.validityDays.toIntOrNull() ?: 90,
                    ),
                )
                val summary = AiWritePermissionsEngine.verifyAiPermissionsChain(context)
                onStateChange(state.copy(grants = updated, chainSummary = summary))
                onBanner("Issued AI Write Permission ${rec.grantId} (${if (rec.abaCompliant) "ABA Op. 512 compliant" else "review warnings"}).")
            },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("btn_ai_grant_create"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Grant AI Write Permission", modifier = Modifier.padding(start = 6.dp))
        }
    }

    item(key = "ai_perm_chain") {
        val context = LocalContext.current
        val brand = LocalAnikaBrandColors.current
        val accent = if (state.chainSummary.isIntact) brand.emerald else MaterialTheme.colorScheme.error
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        if (state.chainSummary.isIntact) Icons.Filled.VerifiedUser else Icons.Filled.ErrorOutline,
                        contentDescription = "AI permissions chain status",
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(state.chainSummary.message, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = accent)
                }
                Text("Head: ${state.chainSummary.headHash}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    onClick = {
                        val grants = AiWritePermissionsEngine.loadGrants(context)
                        val events = AiWritePermissionsEngine.loadAuditEvents(context)
                        val summary = AiWritePermissionsEngine.verifyAiPermissionsChain(context)
                        onStateChange(state.copy(grants = grants, auditEvents = events, chainSummary = summary))
                        onBanner(summary.message)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_ai_verify_chain"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Verify AI Permission Chain", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }

    items(state.grants.reversed(), key = { "ai_grant_${it.grantId}" }) { rec ->
        val context = LocalContext.current
        val brand = LocalAnikaBrandColors.current
        val cardAccent = when {
            rec.status == AiGrantStatus.REVOKED -> MaterialTheme.colorScheme.error
            rec.abaCompliant -> brand.emerald
            else -> brand.cyan
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, cardAccent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${rec.grantId} · ${rec.status.name}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cardAccent, modifier = Modifier.weight(1f))
                    Row {
                        IconButton(onClick = {
                            onCopyText(rec.grantId, rec.documentText)
                            onBanner("Copied AI write permission ${rec.grantId}.")
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${rec.grantId}", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = {
                            val ok = AndroidDocumentExportHelper.printOrSavePdf(context, "AI_Grant_${rec.grantId}", "AI Write Permission ${rec.grantId}", rec.documentText, rec.recordSha256)
                            onBanner(if (ok) "Opened Save-as-PDF for ${rec.grantId}." else "Print framework unavailable.")
                        }) {
                            Icon(Icons.Filled.Print, contentDescription = "Print PDF ${rec.grantId}", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Text("${rec.authorizedUserOrRole} · Matter: ${rec.matterId}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                Text("${rec.scopes.size} scope(s) · ${rec.complianceNotes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (rec.status == AiGrantStatus.ACTIVE) {
                    OutlinedButton(
                        onClick = {
                            val updated = AiWritePermissionsEngine.revokeAiWritePermission(context, rec.grantId)
                            val summary = AiWritePermissionsEngine.verifyAiPermissionsChain(context)
                            onStateChange(state.copy(grants = updated, chainSummary = summary))
                            onBanner("Revoked AI Write Permission ${rec.grantId} and re-verified ledger.")
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_ai_revoke_${rec.grantId}"),
                    ) {
                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Revoke Grant", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }

    if (state.auditEvents.isNotEmpty()) {
        item(key = "ai_perm_audit_log") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Recent AI Write Execution Log (${state.auditEvents.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    state.auditEvents.take(8).forEach { ev ->
                        Text(
                            "• ${ev.eventId} [${ev.modelUsed}] ${ev.actionLabel} · Redacted=${ev.redactionApplied}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiGuardCheckbox(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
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
