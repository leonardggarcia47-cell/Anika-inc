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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.OkHttpConnectionTransport
import com.example.ucc.LawEnforcementAuditEngine
import com.example.ucc.LeAuditControl
import com.example.ucc.LeAuditGrade
import com.example.ucc.LeControlStatus
import com.example.ui.theme.LocalAnikaBrandColors

private enum class LeSubTab(val label: String, val tag: String) {
    AUDIT("Dept Audit", "le_sub_audit"),
    INCIDENT("Incident & Force", "le_sub_incident"),
    METRICS("Metrics Engine", "le_sub_metrics"),
    RECORDS("Records Request", "le_sub_records"),
    LINKS("Oversight Links", "le_sub_links"),
}

@Composable
fun LawEnforcementAuditPanel(
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    transport: ConnectionHttpTransport = remember { OkHttpConnectionTransport() },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var subTab by remember { mutableStateOf(LeSubTab.AUDIT) }
    var departmentName by remember { mutableStateOf("Local Police Department") }
    var bannerText by remember { mutableStateOf<String?>(null) }

    var controls by remember { mutableStateOf(LawEnforcementAuditEngine.loadControls(context)) }
    val scoreSummary = remember(controls) { LawEnforcementAuditEngine.computeAuditScore(controls) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("le_audit_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Policy,
                        contentDescription = null,
                        tint = brand.cyan,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Law Enforcement Audit Engine",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Text(
                    text = LawEnforcementAuditEngine.INDEPENDENT_OVERSIGHT_NOTICE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LeSubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = subTab == tab,
                            onClick = { subTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag(tab.tag),
                        )
                    }
                }
            }
        }

        bannerText?.let { msg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = brand.emeraldContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("le_status_banner"),
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = brand.emerald,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        when (subTab) {
            LeSubTab.AUDIT -> {
                val gradeColor = when (scoreSummary.grade) {
                    LeAuditGrade.EXEMPLARY -> brand.emerald
                    LeAuditGrade.SATISFACTORY -> brand.cyan
                    LeAuditGrade.MONITORING_RECOMMENDED -> brand.amber
                    LeAuditGrade.SYSTEMIC_RISK -> MaterialTheme.colorScheme.error
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, gradeColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("le_audit_summary_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = departmentName,
                            onValueChange = { departmentName = it },
                            label = { Text("Local Department / Agency Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("le_dept_name_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Weighted Score: ${scoreSummary.weightedScorePct}% (${scoreSummary.passCount}/${scoreSummary.totalCount} PASS)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = scoreSummary.grade.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = gradeColor,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { scoreSummary.weightedScorePct / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = scoreSummary.monellExposureNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider()
                        OutlinedButton(
                            onClick = {
                                val (json, sha) = LawEnforcementAuditEngine.exportAuditDossierJson(
                                    departmentName = departmentName,
                                    controls = controls,
                                )
                                onCopyText("le-department-audit.json", json)
                                bannerText = "Exported audit dossier JSON (SHA-256 ${sha.take(12)}...)."
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("le_export_dossier_btn"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Tamper-Evident Audit Dossier (JSON)")
                        }
                    }
                }

                controls.forEach { ctrl ->
                    LeControlCard(
                        control = ctrl,
                        onCycle = {
                            controls = LawEnforcementAuditEngine.cycleControlStatus(context, ctrl.id)
                            bannerText = "Updated ${ctrl.title}."
                        },
                    )
                }
            }

            LeSubTab.INCIDENT -> {
                LeIncidentEvaluatorSection(
                    defaultAgency = departmentName,
                    onCopyText = onCopyText,
                    onBanner = { bannerText = it },
                )
            }

            LeSubTab.METRICS -> {
                LeMetricsAnalyzerSection(
                    defaultDepartment = departmentName,
                    onCopyText = onCopyText,
                    onBanner = { bannerText = it },
                )
            }

            LeSubTab.RECORDS -> {
                LePublicRecordsSection(
                    defaultAgency = departmentName,
                    onCopyText = onCopyText,
                    onBanner = { bannerText = it },
                )
            }

            LeSubTab.LINKS -> {
                LeOversightLinksSection(
                    transport = transport,
                    onOpenUrl = onOpenUrl,
                    onBanner = { bannerText = it },
                )
            }
        }
    }
}

@Composable
internal fun LeCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun LeControlCard(
    control: LeAuditControl,
    onCycle: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val (color, icon) = when (control.status) {
        LeControlStatus.PASS -> brand.emerald to Icons.Filled.CheckCircle
        LeControlStatus.PENDING -> brand.amber to Icons.Filled.WarningAmber
        LeControlStatus.DEFICIENT -> MaterialTheme.colorScheme.error to Icons.Filled.WarningAmber
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = control.status.label, tint = color, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${control.domain.label} · Weight ${control.weight}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = brand.cyan,
                )
                Text(control.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(control.authority, style = MaterialTheme.typography.labelSmall, color = color)
                Text(control.requirement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = onCycle,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("le_ctrl_cycle_${control.id}"),
            ) {
                Text(control.status.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
