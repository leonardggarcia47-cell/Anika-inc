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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.OkHttpConnectionTransport
import com.example.ucc.DmvAuditControl
import com.example.ucc.DmvConstitutionalReviewInput
import com.example.ucc.DmvConstitutionalReviewPacket
import com.example.ucc.DmvControlStatus
import com.example.ucc.NhtsaVinApiResult
import com.example.ucc.Ucc9CollateralType
import com.example.ucc.Ucc9LapseStatus
import com.example.ucc.UccDmvConstitutionalAuditEngine
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

private enum class DmvUccSubTab(val label: String, val tag: String) {
    UCC9_AUDIT("UCC Art. 9", "ucc_dmv_sub_ucc9"),
    VIN_DMV("VIN & DMV", "ucc_dmv_sub_vin"),
    CONSTITUTION("Constitution", "ucc_dmv_sub_const"),
    LINKS("Official Links", "ucc_dmv_sub_links"),
}

@Composable
fun UccDmvConstitutionalAuditPanel(
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    transport: ConnectionHttpTransport = remember { OkHttpConnectionTransport() },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var subTab by remember { mutableStateOf(DmvUccSubTab.UCC9_AUDIT) }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var bannerIsError by remember { mutableStateOf(false) }

    // UCC 9 state
    var collateralType by remember { mutableStateOf(Ucc9CollateralType.TITLED_MOTOR_VEHICLE) }
    var filingDebtorName by remember { mutableStateOf("Leonard George Garcia") }
    var dlExactName by remember { mutableStateOf("Leonard George Garcia") }
    var filingDateIso by remember { mutableStateOf("2022-03-15") }
    var authorizedByDebtor by remember { mutableStateOf(true) }

    // VIN & DMV state
    var vinInput by remember { mutableStateOf("1HGCM82633A004352") }
    var nhtsaLoading by remember { mutableStateOf(false) }
    var nhtsaResult by remember { mutableStateOf<NhtsaVinApiResult?>(null) }
    var dmvControls by remember { mutableStateOf(UccDmvConstitutionalAuditEngine.loadDmvControls(context)) }

    // Constitutional Review state
    var subjectLabel by remember { mutableStateOf("License Suspension Notice Review") }
    var writtenNotice by remember { mutableStateOf(true) }
    var hearingOpportunity by remember { mutableStateOf(true) }
    var validStop by remember { mutableStateOf(true) }
    var dppaCited by remember { mutableStateOf(true) }
    var modelYearInput by remember { mutableStateOf("2022") }
    var odometerProvided by remember { mutableStateOf(false) }
    var savedPackets by remember { mutableStateOf(UccDmvConstitutionalAuditEngine.loadReviewPackets(context)) }

    fun setBanner(msg: String, isError: Boolean = false) {
        bannerText = msg
        bannerIsError = isError
    }

    val uccAudit = remember(collateralType, filingDebtorName, dlExactName, filingDateIso, authorizedByDebtor) {
        UccDmvConstitutionalAuditEngine.evaluateUcc9Perfection(
            collateralType = collateralType,
            filingDebtorName = filingDebtorName,
            driversLicenseExactName = dlExactName,
            filingDateIso = filingDateIso,
            authorizedByDebtor = authorizedByDebtor,
        )
    }

    val vinDecoded = remember(vinInput) {
        UccDmvConstitutionalAuditEngine.validateAndDecodeVin(vinInput)
    }

    val reviewPreview = remember(
        subjectLabel, writtenNotice, hearingOpportunity, validStop, dppaCited, modelYearInput, odometerProvided,
    ) {
        UccDmvConstitutionalAuditEngine.evaluateConstitutionalDmvReview(
            DmvConstitutionalReviewInput(
                subjectLabel = subjectLabel,
                writtenNoticeProvided = writtenNotice,
                hearingOpportunityProvided = hearingOpportunity,
                stopHadReasonableSuspicionOrCheckpoint = validStop,
                dppaPermissibleUseCited = dppaCited,
                vehicleModelYear = modelYearInput.toIntOrNull() ?: 2022,
                odometerDisclosureProvided = odometerProvided,
            ),
        )
    }

    val dmvPassCount = dmvControls.count { it.status == DmvControlStatus.PASS }
    val dmvReadiness = if (dmvControls.isEmpty()) 0f else dmvPassCount.toFloat() / dmvControls.size.toFloat()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("ucc_dmv_audit_panel"),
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
                    Icon(Icons.Filled.Balance, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(22.dp))
                    Text(
                        text = "UCC Art. 9, DMV Audit & Constitutional Review",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Text(
                    text = "Grounded in enacted UCC Articles 9 & 12, NHTSA/ISO 3779 VIN rules, 49 U.S.C. § 32705 odometer law, DPPA, and U.S. Supreme Court Due Process / 4th Amendment precedent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DmvUccSubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = subTab == tab,
                            onClick = { subTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag(tab.tag),
                        )
                    }
                }
            }
        }

        bannerText?.let { msg ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (bannerIsError) MaterialTheme.colorScheme.errorContainer else brand.emeraldContainer,
                modifier = Modifier.fillMaxWidth().testTag("dmv_status_banner"),
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = if (bannerIsError) MaterialTheme.colorScheme.onErrorContainer else brand.emerald,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        when (subTab) {
            DmvUccSubTab.UCC9_AUDIT -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Collateral Perfection Rule (§§ 9-309 to 9-314)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Ucc9CollateralType.entries.forEach { type ->
                                FilterChip(
                                    selected = collateralType == type,
                                    onClick = { collateralType = type },
                                    label = { Text(type.label) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = filingDebtorName,
                            onValueChange = { filingDebtorName = it },
                            label = { Text("UCC-1 Debtor Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("ucc9_debtor_input"),
                        )
                        OutlinedTextField(
                            value = dlExactName,
                            onValueChange = { dlExactName = it },
                            label = { Text("Unexpired DL / State ID Name (§ 9-503 Alt. A)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("ucc9_dl_input"),
                        )
                        OutlinedTextField(
                            value = filingDateIso,
                            onValueChange = { filingDateIso = it },
                            label = { Text("Filing Date (YYYY-MM-DD, § 9-515 5-yr clock)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("ucc9_date_input"),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = authorizedByDebtor, onCheckedChange = { authorizedByDebtor = it })
                            Text("Authorized by debtor / signed security agreement (§ 9-509)", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                val accent = if (uccAudit.overallCompliant) brand.emerald else brand.amber
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, accent),
                    modifier = Modifier.fillMaxWidth().testTag("ucc9_audit_result"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = if (uccAudit.overallCompliant) "UCC-1 AUDIT: COMPLIANT" else "UCC-1 AUDIT: ACTION / WARNING",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                        )
                        Text(uccAudit.debtorNameDiagnostic, style = MaterialTheme.typography.bodySmall)
                        val lapseColor = when (uccAudit.lapseStatus) {
                            Ucc9LapseStatus.ACTIVE -> brand.emerald
                            Ucc9LapseStatus.CONTINUATION_WINDOW_OPEN -> brand.amber
                            else -> MaterialTheme.colorScheme.error
                        }
                        Text(
                            text = "§ 9-515 Lapse: ${uccAudit.lapseStatus.label} (Lapses ${uccAudit.lapseDateIso}, Window ${uccAudit.continuationWindowStartIso})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = lapseColor,
                        )
                        uccAudit.findings.forEach { f ->
                            Text("• $f", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(
                            onClick = {
                                val text = buildString {
                                    appendLine("UCC Article 9 Audit Report")
                                    appendLine("Collateral: ${uccAudit.collateralType.label} (${uccAudit.collateralType.citation})")
                                    appendLine("Debtor Name Check: ${uccAudit.debtorNameDiagnostic}")
                                    appendLine("Lapse Status: ${uccAudit.lapseStatus.label} (Lapses ${uccAudit.lapseDateIso})")
                                    uccAudit.findings.forEach { appendLine("- $it") }
                                    appendLine("SHA-256: ${uccAudit.reportSha256}")
                                }
                                onCopyText("UCC Art. 9 Audit", text)
                                setBanner("Copied UCC Art. 9 audit report.")
                            },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Audit Report")
                        }
                    }
                }
            }

            DmvUccSubTab.VIN_DMV -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (vinDecoded.isCheckDigitValid) brand.emerald else brand.amber),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = brand.cyan)
                            Text("17-Char VIN Validator & NHTSA vPIC Probe", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        OutlinedTextField(
                            value = vinInput,
                            onValueChange = { vinInput = it.uppercase() },
                            label = { Text("Vehicle Identification Number (VIN)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("dmv_vin_input"),
                        )
                        Text(
                            text = vinDecoded.summary,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = if (vinDecoded.isCheckDigitValid) brand.emerald else MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("dmv_vin_summary"),
                        )
                        Button(
                            onClick = {
                                nhtsaLoading = true
                                scope.launch {
                                    val r = UccDmvConstitutionalAuditEngine.probeNhtsaVin(vinInput, transport)
                                    nhtsaResult = r
                                    nhtsaLoading = false
                                    setBanner(r.summary, isError = !r.ok)
                                }
                            },
                            enabled = !nhtsaLoading && vinDecoded.isValidLength,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("dmv_nhtsa_probe_btn"),
                        ) {
                            Text(if (nhtsaLoading) "Querying NHTSA vPIC..." else "Verify Live with NHTSA vPIC")
                        }
                        nhtsaResult?.let { nr ->
                            Text(
                                text = nr.summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (nr.ok) brand.emerald else MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("DMV Title, Lien & Odometer Checklist ($dmvPassCount/${dmvControls.size} PASS)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        LinearProgressIndicator(progress = { dmvReadiness }, modifier = Modifier.fillMaxWidth())
                    }
                }

                dmvControls.forEach { ctrl ->
                    DmvChecklistRow(ctrl) {
                        dmvControls = UccDmvConstitutionalAuditEngine.cycleDmvControlStatus(context, ctrl.id)
                    }
                }
            }

            DmvUccSubTab.CONSTITUTION -> {
                UccDmvConstitutionalAuditEngine.constitutionalPrinciples.forEach { p ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(p.amendmentOrStatute, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = brand.cyan)
                            Text(p.leadingAuthority, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            Text(p.dmvAndCommercialRule, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Gavel, contentDescription = null, tint = brand.amber)
                            Text("DMV Due Process & Record-Audit Packet", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        OutlinedTextField(
                            value = subjectLabel,
                            onValueChange = { subjectLabel = it },
                            label = { Text("Audit / Notice Subject") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("dmv_const_subject_input"),
                        )
                        OutlinedTextField(
                            value = modelYearInput,
                            onValueChange = { modelYearInput = it },
                            label = { Text("Vehicle Model Year (20-yr odometer check)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ConstCheckRow("Written notice provided before/with action (14th Amend.)", writtenNotice) { writtenNotice = it }
                        ConstCheckRow("Meaningful administrative hearing offered (Bell v. Burson)", hearingOpportunity) { hearingOpportunity = it }
                        ConstCheckRow("Stop had articulable suspicion / neutral checkpoint (4th Amend.)", validStop) { validStop = it }
                        ConstCheckRow("DPPA § 2721 permissible use cited for record request", dppaCited) { dppaCited = it }
                        ConstCheckRow("Signed federal odometer disclosure provided (49 U.S.C. § 32705)", odometerProvided) { odometerProvided = it }
                        HorizontalDivider()
                        val statusColor = when (reviewPreview.status) {
                            "COMPLIANT" -> brand.emerald
                            "DUE_PROCESS_REVIEW" -> brand.amber
                            else -> MaterialTheme.colorScheme.error
                        }
                        Text("Status: ${reviewPreview.status}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = statusColor, modifier = Modifier.testTag("dmv_const_status"))
                        reviewPreview.findings.forEach { f ->
                            Text("• $f", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    savedPackets = UccDmvConstitutionalAuditEngine.saveReviewPacket(context, reviewPreview)
                                    setBanner("Saved Constitutional DMV packet ${reviewPreview.id}.")
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("dmv_const_save_btn"),
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Packet")
                            }
                            OutlinedButton(
                                onClick = {
                                    onCopyText("Constitutional DMV Audit", reviewPreview.packetText)
                                    setBanner("Copied packet (SHA-256 ${reviewPreview.sha256.take(12)}...).")
                                },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy")
                            }
                        }
                    }
                }

                savedPackets.forEach { pkt ->
                    SavedConstPacketRow(pkt) {
                        onCopyText(pkt.subjectLabel, pkt.packetText)
                        setBanner("Copied saved packet ${pkt.id}.")
                    }
                }
            }

            DmvUccSubTab.LINKS -> {
                UccDmvConstitutionalAuditEngine.officialLinks.forEach { link ->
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
private fun DmvChecklistRow(ctrl: DmvAuditControl, onCycle: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    val (color, icon) = when (ctrl.status) {
        DmvControlStatus.PASS -> brand.emerald to Icons.Filled.CheckCircle
        DmvControlStatus.PENDING -> brand.amber to Icons.Filled.WarningAmber
        DmvControlStatus.DEFICIENT -> MaterialTheme.colorScheme.error to Icons.Filled.WarningAmber
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = ctrl.status.label, tint = color, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(ctrl.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(ctrl.authority, style = MaterialTheme.typography.labelSmall, color = color)
                Text(ctrl.requirement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = onCycle, modifier = Modifier.minimumInteractiveComponentSize().testTag("dmv_cycle_${ctrl.id}")) {
                Text(ctrl.status.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun ConstCheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SavedConstPacketRow(pkt: DmvConstitutionalReviewPacket, onCopy: () -> Unit) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${pkt.subjectLabel} (${pkt.id})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Text("Status: ${pkt.status} · SHA-256: ${pkt.sha256.take(18)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
            }
            IconButton(onClick = onCopy, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy packet ${pkt.id}")
            }
        }
    }
}
