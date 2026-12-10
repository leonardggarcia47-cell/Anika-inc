package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BusinessDepartment
import com.example.data.model.BusinessRecordType
import com.example.data.model.HighRiskGateType
import com.example.data.model.IncidentSeverity
import com.example.data.model.RbacAction
import com.example.data.model.RbacRoleCategory
import com.example.data.model.SecuritySensitivityLevel
import com.example.nexus.MuseBusinessOpsUiState
import com.example.ui.theme.LocalAnikaBrandColors

fun LazyListScope.bizSecurityGovernanceSection(
    state: MuseBusinessOpsUiState,
    onEvaluateRbac: (String, BusinessDepartment, BusinessRecordType, RbacAction) -> Unit,
    onAssignRbacPrincipal: (String, RbacRoleCategory, String, Double) -> Unit,
    onCertifyAccessReview: (String) -> Unit,
    onRequestHighRiskGate: (HighRiskGateType, String, BusinessDepartment, String, String, Double, String) -> Unit,
    onAuthorizeHighRiskGate: (String, String, String) -> Unit,
    onCreateIncident: (String, IncidentSeverity, String, String) -> Unit,
    onAdvanceIncident: (String) -> Unit,
    onValidateBackup: (String) -> Unit,
    onVerifyRecovery: (String) -> Unit,
) {
    item(key = "sec_posture_cadence") {
        val brand = LocalAnikaBrandColors.current
        val p = state.securityPosture
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_sec_posture_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SECTION 43 · ENTERPRISE SECURITY, RBAC & CONTINUITY POSTURE",
                    style = MaterialTheme.typography.labelMedium,
                    color = brand.cyan,
                    fontWeight = FontWeight.Bold,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BizMetricTile(
                        label = "RBAC Certified",
                        value = "${p.certifiedPrincipals}/${p.totalPrincipals}",
                        tag = "LEAST PRIV",
                        modifier = Modifier.weight(1f),
                    )
                    BizMetricTile(
                        label = "Pending Gates",
                        value = "${p.pendingGatesCount}",
                        tag = "MFA/DUAL",
                        modifier = Modifier.weight(1f),
                    )
                    BizMetricTile(
                        label = "Open Incidents",
                        value = "${p.openIncidentsCount}",
                        tag = "6-STAGE",
                        modifier = Modifier.weight(1f),
                    )
                    BizMetricTile(
                        label = "DR Verified",
                        value = "${p.verifiedContinuityPlansCount}/${p.totalContinuityPlansCount}",
                        tag = "RTO/RPO",
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "Operational Cadence Baseline",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                )
                p.cadenceSchedule.forEach { item ->
                    Text(
                        text = "• ${item.frequency.label}: ${item.controlName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    item(key = "sec_rbac_evaluator") {
        var selectedPrincipalId by remember { mutableStateOf("RBAC-AGENT-ORCHESTRATOR") }
        var selectedAction by remember { mutableStateOf(RbacAction.INITIATE_PAYMENT) }
        var newName by remember { mutableStateOf("") }
        var selectedRole by remember { mutableStateOf(RbacRoleCategory.OPERATOR_SPECIALIST) }

        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_sec_rbac_eval_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "RBAC ACCESS EVALUATOR & ROLE ASSIGNMENT (SEC 43.1)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.rbacPolicies.forEach { pol ->
                        FilterChip(
                            selected = selectedPrincipalId == pol.principalId,
                            onClick = { selectedPrincipalId = pol.principalId },
                            label = { Text(pol.roleCategory.take(14)) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        RbacAction.READ,
                        RbacAction.CREATE,
                        RbacAction.APPROVE,
                        RbacAction.SUBMIT,
                        RbacAction.INITIATE_PAYMENT,
                        RbacAction.EMERGENCY_OVERRIDE,
                    ).forEach { act ->
                        FilterChip(
                            selected = selectedAction == act,
                            onClick = { selectedAction = act },
                            label = { Text(act.name) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                Button(
                    onClick = {
                        onEvaluateRbac(
                            selectedPrincipalId,
                            BusinessDepartment.BANKING_PAYMENTS,
                            BusinessRecordType.ORGANIZATION,
                            selectedAction,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_rbac_eval_btn"),
                ) { Text("Evaluate RBAC Boundary") }

                state.lastRbacCheckResult?.let { eval ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (eval.allowed) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        modifier = Modifier.fillMaxWidth().testTag("biz_rbac_eval_result"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Verdict: ${if (eval.allowed) "PERMITTED" else "DENIED"} (${eval.roleCategory})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(eval.reason, style = MaterialTheme.typography.bodySmall)
                            eval.requiresHighRiskGate?.let { gate ->
                                Text("Mandatory Gate: ${gate.label}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Assign New Principal / Liaison Name") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RbacRoleCategory.entries.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = { Text(role.displayName) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onAssignRbacPrincipal(newName, selectedRole, BusinessDepartment.TOOL_CENTER.name, 5000.0)
                            newName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_assign_rbac_btn"),
                ) { Text("Assign Role & Emit Audit Event") }
            }
        }
    }

    items(items = state.rbacPolicies, key = { it.principalId }) { pol ->
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_rbac_card_${pol.principalId}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${pol.principalName} [${pol.roleCategory}]", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = "Dept: ${pol.departmentScope} | Ceiling: ${pol.sensitivityCeiling} | MaxTx: $${pol.amountThresholdUsd.toLong()} | StandingHighRisk=${pol.isStandingPrivilegeAllowed}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = "Review: ${pol.accessReviewStatus} (${pol.lastAccessReviewUtc})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (pol.accessReviewStatus != "CERTIFIED") {
                    Button(
                        onClick = { onCertifyAccessReview(pol.principalId) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_certify_rbac_${pol.principalId}"),
                    ) { Text("Certify Access Review Attestation") }
                }
            }
        }
    }

    item(key = "sec_gates_header_creator") {
        var selectedGateType by remember { mutableStateOf(HighRiskGateType.MASS_EXPORT_DLP_OVERRIDE) }
        var justification by remember { mutableStateOf("Quarterly CPA Audit Export Package") }
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_sec_gate_creator_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "HIGH-RISK AUTHORIZATION GATES (7 CONTROLS · SEC 43.2)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HighRiskGateType.entries.forEach { gt ->
                        FilterChip(
                            selected = selectedGateType == gt,
                            onClick = { selectedGateType = gt },
                            label = { Text(gt.label) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                Text(selectedGateType.policySummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = justification,
                    onValueChange = { justification = it },
                    label = { Text("Audit Justification / Target Context") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onRequestHighRiskGate(
                            selectedGateType,
                            "ORG-ANIKA-INC",
                            BusinessDepartment.SECURITY_CONTINUITY,
                            "RBAC-LEAD-FINANCE",
                            selectedGateType.label,
                            7500.0,
                            justification,
                        )
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_request_gate_btn"),
                ) { Text("Stage High-Risk Gate") }
            }
        }
    }

    items(items = state.securityGates, key = { it.gateId }) { gate ->
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_gate_card_${gate.gateId}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${gate.gateId} · ${gate.gateType} [${gate.status}]", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(gate.requestedActionSummary, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "MFA=${gate.mfaVerified}/${gate.requiresMfa} | DualControl=${gate.requiresDualControl} | VaultChecked=${gate.credentialVaultChecked} | Target=${gate.targetRecordId}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                )
                if (gate.status == "PENDING_GATE") {
                    Button(
                        onClick = {
                            onAuthorizeHighRiskGate(
                                gate.gateId,
                                "RBAC-OWNER-LEONARD",
                                if (gate.requiresDualControl) "RBAC-OFFICER-CORP" else "",
                            )
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_authorize_gate_${gate.gateId}"),
                    ) { Text(if (gate.requiresDualControl) "Authorize Gate (Owner + Co-Signer MFA)" else "Authorize Gate (Owner MFA + Vault)") }
                }
            }
        }
    }

    item(key = "sec_incident_creator") {
        var incTitle by remember { mutableStateOf("Anomalous External Export Attempt") }
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_sec_incident_creator_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "6-STAGE INCIDENT RESPONSE FRAMEWORK (SEC 43.3)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedTextField(
                    value = incTitle,
                    onValueChange = { incTitle = it },
                    label = { Text("Incident Title") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onCreateIncident(
                            incTitle,
                            IncidentSeverity.HIGH,
                            "DLP_GUARD",
                            "Triggered from Section 43 Incident Response Manager.",
                        )
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_log_incident_btn"),
                ) { Text("Log Security Incident (Stage 1: Detection)") }
            }
        }
    }

    items(items = state.securityIncidents, key = { it.incidentId }) { inc ->
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_incident_card_${inc.incidentId}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${inc.incidentId} [${inc.severity}] · ${inc.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Stage: ${inc.stage} | Status: ${inc.status} | Source: ${inc.detectionSource}", style = MaterialTheme.typography.labelSmall)
                Text(inc.summary, style = MaterialTheme.typography.bodySmall)
                if (inc.containmentActionsCsv.isNotBlank()) {
                    Text("Containment: ${inc.containmentActionsCsv}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                }
                if (inc.status != "CLOSED") {
                    Button(
                        onClick = { onAdvanceIncident(inc.incidentId) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_advance_incident_${inc.incidentId}"),
                    ) { Text("Advance Incident Response Stage") }
                }
            }
        }
    }

    items(items = state.continuityPlans, key = { it.planId }) { plan ->
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_continuity_card_${plan.planId}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${plan.criticalityTier} · ${plan.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("RTO: ${plan.rtoMinutes}m | RPO: ${plan.rpoMinutes}m | Status: ${plan.recoveryVerificationStatus}", style = MaterialTheme.typography.labelSmall)
                Text("SHA-256: ${plan.backupChecksumSha256.take(24)}… | RestoreTested=${plan.restoreTestPassed}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                Text(plan.ownerRunbookNotes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onValidateBackup(plan.planId) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_validate_backup_${plan.planId}"),
                    ) { Text("Validate SHA-256") }
                    Button(
                        onClick = { onVerifyRecovery(plan.planId) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_verify_recovery_${plan.planId}"),
                    ) { Text("Verify Recovery") }
                }
            }
        }
    }
}
