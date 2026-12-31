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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.ucc.FedTaxAuditInput
import com.example.ucc.FedTaxAuditPacket
import com.example.ucc.FedTaxConstitutionalAuditEngine
import com.example.ucc.FedTaxControl
import com.example.ucc.FedTaxControlStatus
import com.example.ucc.FedTaxEvaluationCategory
import com.example.ui.theme.LocalAnikaBrandColors

private enum class FedTaxSubTab(val label: String, val tag: String) {
    EVALUATOR("Tax & UCC Evaluator", "fed_tax_sub_eval"),
    CONTROLS("Statutory Controls", "fed_tax_sub_ctrl"),
    LINKS("Official Legal Links", "fed_tax_sub_links"),
}

@Composable
fun FedTaxConstitutionalAuditPanel(
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var subTab by remember { mutableStateOf(FedTaxSubTab.EVALUATOR) }
    var bannerText by remember { mutableStateOf<String?>(null) }

    var subjectName by remember { mutableStateOf("Federal Reserve System / Member Entity") }
    var category by remember { mutableStateOf(FedTaxEvaluationCategory.FEDERAL_RESERVE_TAX_EXEMPTION) }
    var assert531 by remember { mutableStateOf(true) }
    var assertDirect by remember { mutableStateOf(false) }
    var assert16th by remember { mutableStateOf(true) }
    var assertUcc9 by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("Reviewing 12 U.S.C. § 531 tax exemption and Article I taxing powers.") }

    var controls by remember { mutableStateOf(FedTaxConstitutionalAuditEngine.loadControls(context)) }
    var savedPackets by remember { mutableStateOf(FedTaxConstitutionalAuditEngine.loadTaxPackets(context)) }

    val packet = remember(subjectName, category, assert531, assertDirect, assert16th, assertUcc9, notes) {
        FedTaxConstitutionalAuditEngine.evaluateFedTaxAudit(
            FedTaxAuditInput(
                entityOrSubjectName = subjectName,
                category = category,
                assertsFederalReserveExemptionUnder531 = assert531,
                assertsDirectTaxApportionmentRule = assertDirect,
                assertsSixteenthAmendmentScope = assert16th,
                assertsUccArticle9CollateralScope = assertUcc9,
                additionalContextNotes = notes,
            ),
        )
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .testTag("fed_tax_audit_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(22.dp))
                    Text("Fed Reserve & UCC Constitutional Tax Audit", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Text(
                    text = FedTaxConstitutionalAuditEngine.NOTICE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FedTaxSubTab.entries.forEach { tab ->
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
                modifier = Modifier.fillMaxWidth().testTag("fed_tax_status_banner"),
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
            FedTaxSubTab.EVALUATOR -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Constitutional & Statutory Tax Evaluator", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = subjectName,
                            onValueChange = { subjectName = it },
                            label = { Text("Subject / Entity Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FedTaxEvaluationCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat.label) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }
                        FedTaxCheckRow("Asserts 12 U.S.C. § 531 Federal Reserve Exemption", assert531) { assert531 = it }
                        FedTaxCheckRow("Asserts Article I Direct Tax Apportionment Rule", assertDirect) { assertDirect = it }
                        FedTaxCheckRow("Asserts 16th Amendment Income Tax Scope", assert16th) { assert16th = it }
                        FedTaxCheckRow("Asserts UCC Article 9 Secured Party Exemption", assertUcc9) { assertUcc9 = it }
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Auditor / Legal Context Notes") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        HorizontalDivider()
                        Text(
                            text = "Finding Status: ${packet.findingStatus}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = brand.cyan,
                            modifier = Modifier.testTag("fed_tax_packet_status"),
                        )
                        packet.legalCitations.forEach { cit ->
                            Text("• $cit", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    savedPackets = FedTaxConstitutionalAuditEngine.saveTaxPacket(context, packet)
                                    bannerText = "Saved tax audit packet ${packet.id}."
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("fed_tax_save_btn"),
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Packet")
                            }
                            OutlinedButton(
                                onClick = {
                                    onCopyText(packet.id, packet.analysisText)
                                    bannerText = "Copied ${packet.id} (SHA-256 ${packet.sha256.take(12)}...)."
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("fed_tax_copy_btn"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy")
                            }
                        }
                    }
                }

                savedPackets.forEach { p ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.id} · ${p.subjectName} (${p.findingStatus})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Text("SHA-256: ${p.sha256.take(18)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            }
                            IconButton(
                                onClick = {
                                    onCopyText(p.id, p.analysisText)
                                    bannerText = "Copied ${p.id}."
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy packet ${p.id}")
                            }
                        }
                    }
                }
            }

            FedTaxSubTab.CONTROLS -> {
                controls.forEach { ctrl ->
                    FedTaxControlCard(ctrl) {
                        controls = FedTaxConstitutionalAuditEngine.cycleControlStatus(context, ctrl.id)
                        bannerText = "Updated ${ctrl.title}."
                    }
                }
            }

            FedTaxSubTab.LINKS -> {
                FedTaxConstitutionalAuditEngine.officialResources.forEach { link ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        onClick = { onOpenUrl(link.url) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(link.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                Text(link.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open ${link.title}", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FedTaxCheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun FedTaxControlCard(control: FedTaxControl, onCycle: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    val (color, icon) = when (control.status) {
        FedTaxControlStatus.COMPLIANT -> brand.emerald to Icons.Filled.CheckCircle
        FedTaxControlStatus.PENDING -> brand.amber to Icons.Filled.WarningAmber
        FedTaxControlStatus.STATUTORY_REVIEW -> brand.cyan to Icons.Filled.WarningAmber
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = control.status.label, tint = color, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(control.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text("${control.statutoryCitation} · ${control.constitutionalReference}", style = MaterialTheme.typography.labelSmall, color = color)
                Text(control.requirement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = onCycle, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(control.status.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
