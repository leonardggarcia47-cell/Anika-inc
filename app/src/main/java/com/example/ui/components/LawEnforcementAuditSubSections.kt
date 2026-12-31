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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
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
import com.example.ucc.LawEnforcementAuditEngine
import com.example.ucc.LeDepartmentMetricsInput
import com.example.ucc.LeEncounterType
import com.example.ucc.LeEndpointProbeResult
import com.example.ucc.LeIncidentEvaluationInput
import com.example.ucc.LePublicRecordsRequestInput
import com.example.ucc.LeRecordCategory
import com.example.ucc.PublicRecordsLaw
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

@Composable
internal fun LeIncidentEvaluatorSection(
    defaultAgency: String,
    onCopyText: (String, String) -> Unit,
    onBanner: (String) -> Unit,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var incidentRef by remember { mutableStateOf("CASE-2026-0142") }
    var encounterType by remember { mutableStateOf(LeEncounterType.TRAFFIC_STOP) }
    var hasCause by remember { mutableStateOf(true) }
    var mirandaGiven by remember { mutableStateOf(true) }
    var bwcOn by remember { mutableStateOf(true) }
    var forceUsed by remember { mutableStateOf(false) }
    var severeCrime by remember { mutableStateOf(false) }
    var immediateThreat by remember { mutableStateOf(false) }
    var activeResistance by remember { mutableStateOf(false) }
    var deEscalation by remember { mutableStateOf(true) }
    var medicalAid by remember { mutableStateOf(true) }
    var supReview by remember { mutableStateOf(true) }
    var bradyNeeded by remember { mutableStateOf(false) }
    var bradyDisclosed by remember { mutableStateOf(false) }

    var savedPackets by remember { mutableStateOf(LawEnforcementAuditEngine.loadIncidentPackets(context)) }

    val packet = remember(
        defaultAgency, incidentRef, encounterType, hasCause, mirandaGiven, bwcOn,
        forceUsed, severeCrime, immediateThreat, activeResistance, deEscalation,
        medicalAid, supReview, bradyNeeded, bradyDisclosed,
    ) {
        LawEnforcementAuditEngine.evaluateIncident(
            LeIncidentEvaluationInput(
                agencyName = defaultAgency,
                incidentRef = incidentRef,
                encounterType = encounterType,
                reasonableSuspicionOrProbableCause = hasCause,
                mirandaWarningGivenWhenCustodial = mirandaGiven,
                bwcActivatedAsRequired = bwcOn,
                forceUsed = forceUsed,
                severeCrimeAlleged = severeCrime,
                immediateSafetyThreat = immediateThreat,
                activeResistanceOrFlight = activeResistance,
                deEscalationAttempted = deEscalation,
                medicalAidRenderedIfNeeded = medicalAid,
                supervisoryReviewCompleted = supReview,
                bradyGiglioDisclosureRequired = bradyNeeded,
                bradyGiglioDisclosedToProsecutor = bradyDisclosed,
            ),
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Gavel, contentDescription = null, tint = brand.cyan)
                Text("Constitutional Incident & Force Review", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            OutlinedTextField(
                value = incidentRef,
                onValueChange = { incidentRef = it },
                label = { Text("Incident / Case Reference") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LeEncounterType.entries.forEach { type ->
                    FilterChip(
                        selected = encounterType == type,
                        onClick = { encounterType = type },
                        label = { Text(type.label) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }
            LeCheckRow("Reasonable suspicion / probable cause documented (4th Amend.)", hasCause) { hasCause = it }
            if (encounterType == LeEncounterType.CUSTODIAL_ARREST) {
                LeCheckRow("Miranda warnings given before custodial questioning (5th Amend.)", mirandaGiven) { mirandaGiven = it }
            }
            LeCheckRow("Body-worn camera activated as required", bwcOn) { bwcOn = it }
            LeCheckRow("Reportable use of force occurred", forceUsed) { forceUsed = it }
            if (forceUsed) {
                LeCheckRow("Graham: Severe crime at issue", severeCrime) { severeCrime = it }
                LeCheckRow("Graham: Immediate threat to officers/others", immediateThreat) { immediateThreat = it }
                LeCheckRow("Graham: Active resistance or flight", activeResistance) { activeResistance = it }
                LeCheckRow("De-escalation attempted when safe", deEscalation) { deEscalation = it }
                LeCheckRow("Medical aid rendered / assessed post-force", medicalAid) { medicalAid = it }
                LeCheckRow("Uninvolved supervisory review completed", supReview) { supReview = it }
            }
            LeCheckRow("Potential Brady/Giglio disclosure issue identified", bradyNeeded) { bradyNeeded = it }
            if (bradyNeeded) {
                LeCheckRow("Disclosed to prosecutor / Brady coordinator", bradyDisclosed) { bradyDisclosed = it }
            }
            HorizontalDivider()
            val verdictColor = when (packet.verdict) {
                "CONSTITUTIONALLY_SOUND" -> brand.emerald
                "POLICY_REVIEW_NEEDED" -> brand.amber
                else -> MaterialTheme.colorScheme.error
            }
            Text(
                text = "Verdict: ${packet.verdict} · Risk ${packet.monellRiskPoints}/100",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = verdictColor,
                modifier = Modifier.testTag("le_incident_verdict"),
            )
            packet.findings.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        savedPackets = LawEnforcementAuditEngine.saveIncidentPacket(context, packet)
                        onBanner("Saved audit packet ${packet.id}.")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("le_incident_save_btn"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Packet")
                }
                OutlinedButton(
                    onClick = {
                        onCopyText(packet.id, packet.packetText)
                        onBanner("Copied ${packet.id} (SHA-256 ${packet.sha256.take(12)}...).")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("le_incident_copy_btn"),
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
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${p.id} · ${p.incidentRef} (${p.verdict})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    Text("Risk ${p.monellRiskPoints}/100 · SHA-256 ${p.sha256.take(18)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                }
                IconButton(
                    onClick = {
                        onCopyText(p.id, p.packetText)
                        onBanner("Copied ${p.id}.")
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy packet ${p.id}")
                }
            }
        }
    }
}

@Composable
internal fun LeMetricsAnalyzerSection(
    defaultDepartment: String,
    onCopyText: (String, String) -> Unit,
    onBanner: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var officers by remember { mutableStateOf("120") }
    var budget by remember { mutableStateOf("28000000") }
    var stops by remember { mutableStateOf("14500") }
    var searches by remember { mutableStateOf("1120") }
    var arrests by remember { mutableStateOf("1850") }
    var forceCount by remember { mutableStateOf("84") }
    var bwcEligible by remember { mutableStateOf("14500") }
    var bwcRecorded by remember { mutableStateOf("13485") }
    var complaints by remember { mutableStateOf("65") }
    var sustained by remember { mutableStateOf("11") }
    var payouts by remember { mutableStateOf("175000") }
    var stopShare by remember { mutableStateOf("24.0") }
    var popShare by remember { mutableStateOf("18.0") }

    val report = remember(
        defaultDepartment, officers, budget, stops, searches, arrests, forceCount,
        bwcEligible, bwcRecorded, complaints, sustained, payouts, stopShare, popShare,
    ) {
        LawEnforcementAuditEngine.analyzeDepartmentMetrics(
            LeDepartmentMetricsInput(
                departmentName = defaultDepartment,
                swornOfficers = officers.toIntOrNull() ?: 1,
                annualBudgetUsd = budget.toDoubleOrNull() ?: 1.0,
                totalStops = stops.toIntOrNull() ?: 1,
                totalSearches = searches.toIntOrNull() ?: 0,
                totalArrests = arrests.toIntOrNull() ?: 1,
                useOfForceIncidents = forceCount.toIntOrNull() ?: 0,
                bwcEligibleEvents = bwcEligible.toIntOrNull() ?: 1,
                bwcRecordedEvents = bwcRecorded.toIntOrNull() ?: 0,
                citizenComplaints = complaints.toIntOrNull() ?: 0,
                sustainedComplaints = sustained.toIntOrNull() ?: 0,
                civilSettlementPayoutUsd = payouts.toDoubleOrNull() ?: 0.0,
                comparisonGroupStopSharePct = stopShare.toDoubleOrNull() ?: 0.0,
                comparisonGroupPopulationSharePct = popShare.toDoubleOrNull() ?: 0.0,
            ),
        )
    }

    val overallColor = when (report.overallStatus) {
        "AUDIT_TRIGGER" -> MaterialTheme.colorScheme.error
        "ELEVATED_WATCH" -> brand.amber
        else -> brand.emerald
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Analytics, contentDescription = null, tint = brand.cyan)
                Text("Department Oversight Metrics Engine", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Sworn Officers", officers, { officers = it }, Modifier.weight(1f))
                NumField("Budget ($)", budget, { budget = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Total Stops", stops, { stops = it }, Modifier.weight(1f))
                NumField("Searches", searches, { searches = it }, Modifier.weight(1f))
                NumField("Arrests", arrests, { arrests = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Use of Force", forceCount, { forceCount = it }, Modifier.weight(1f))
                NumField("BWC Eligible", bwcEligible, { bwcEligible = it }, Modifier.weight(1f))
                NumField("BWC Logged", bwcRecorded, { bwcRecorded = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Complaints", complaints, { complaints = it }, Modifier.weight(1f))
                NumField("Sustained", sustained, { sustained = it }, Modifier.weight(1f))
                NumField("Payouts ($)", payouts, { payouts = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("Group Stop %", stopShare, { stopShare = it }, Modifier.weight(1f))
                NumField("Group Pop %", popShare, { popShare = it }, Modifier.weight(1f))
            }
            HorizontalDivider()
            Text(
                text = "Overall Status: ${report.overallStatus}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = overallColor,
                modifier = Modifier.testTag("le_metrics_status"),
            )
            report.metrics.forEach { m ->
                val c = when (m.status) {
                    "AUDIT_TRIGGER" -> MaterialTheme.colorScheme.error
                    "ELEVATED_WATCH" -> brand.amber
                    else -> brand.emerald
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                        Text(m.thresholdNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${m.valueText} · ${m.status}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = c)
                }
            }
            OutlinedButton(
                onClick = {
                    val summaryText = buildString {
                        appendLine("DEPARTMENT METRICS REPORT — ${report.departmentName} (${report.overallStatus})")
                        report.metrics.forEach { appendLine("- ${it.label}: ${it.valueText} [${it.status}]") }
                        appendLine("SHA-256: ${report.sha256}")
                    }
                    onCopyText("le-metrics-report.txt", summaryText)
                    onBanner("Copied metrics report (${report.sha256.take(12)}...).")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("le_metrics_copy_btn"),
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy Metrics Summary")
            }
        }
    }
}

@Composable
internal fun LePublicRecordsSection(
    defaultAgency: String,
    onCopyText: (String, String) -> Unit,
    onBanner: (String) -> Unit,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current

    var requester by remember { mutableStateOf("Leonard George Garcia") }
    var agencyAddress by remember { mutableStateOf("records@agency.example.gov") }
    var law by remember { mutableStateOf(PublicRecordsLaw.WASHINGTON_PRA) }
    var dateRange by remember { mutableStateOf("2025-01-01 to 2026-12-30") }
    var caseRef by remember { mutableStateOf("Department-wide oversight audit") }
    var selectedCategories by remember {
        mutableStateOf(setOf(LeRecordCategory.USE_OF_FORCE_REPORTS, LeRecordCategory.BWC_DASHCAM, LeRecordCategory.BRADY_GIGLIO_POLICY))
    }
    var feeWaiver by remember { mutableStateOf(true) }
    var savedRequests by remember { mutableStateOf(LawEnforcementAuditEngine.loadPublicRecordsRequests(context)) }

    val draft = remember(requester, defaultAgency, agencyAddress, law, dateRange, caseRef, selectedCategories, feeWaiver) {
        LawEnforcementAuditEngine.buildPublicRecordsRequest(
            LePublicRecordsRequestInput(
                requesterName = requester,
                agencyName = defaultAgency,
                agencyRecordsAddress = agencyAddress,
                law = law,
                dateRangeLabel = dateRange,
                incidentOrCaseRef = caseRef,
                selectedCategories = selectedCategories,
                requestFeeWaiverPublicInterest = feeWaiver,
            ),
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Description, contentDescription = null, tint = brand.cyan)
                Text("Public Records / FOIA Request Builder", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PublicRecordsLaw.entries.forEach { item ->
                    FilterChip(
                        selected = law == item,
                        onClick = { law = item },
                        label = { Text(item.stateLabel) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }
            Text(
                text = "${law.citation} · Expected response window: ${law.responseBusinessDays} business days",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = brand.cyan,
            )
            OutlinedTextField(requester, { requester = it }, label = { Text("Requester Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(agencyAddress, { agencyAddress = it }, label = { Text("Agency Records Email / Portal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(dateRange, { dateRange = it }, label = { Text("Date Range") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(caseRef, { caseRef = it }, label = { Text("Case / Audit Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            LeRecordCategory.entries.forEach { cat ->
                LeCheckRow(cat.label, cat in selectedCategories) { checked ->
                    selectedCategories = if (checked) selectedCategories + cat else selectedCategories - cat
                }
            }
            LeCheckRow("Include public-interest fee waiver language", feeWaiver) { feeWaiver = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        savedRequests = LawEnforcementAuditEngine.savePublicRecordsRequest(context, draft)
                        onBanner("Saved records request ${draft.id}.")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("le_records_save_btn"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Draft")
                }
                OutlinedButton(
                    onClick = {
                        onCopyText(draft.id, draft.requestText)
                        onBanner("Copied ${draft.id} (${draft.sha256.take(12)}...).")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("le_records_copy_btn"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy")
                }
            }
        }
    }

    savedRequests.forEach { r ->
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${r.id} · ${r.law.stateLabel}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    Text("SHA-256: ${r.sha256.take(18)}...", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                }
                IconButton(
                    onClick = {
                        onCopyText(r.id, r.requestText)
                        onBanner("Copied ${r.id}.")
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy request ${r.id}")
                }
            }
        }
    }
}

@Composable
internal fun LeOversightLinksSection(
    transport: ConnectionHttpTransport,
    onOpenUrl: (String) -> Unit,
    onBanner: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()
    var probing by remember { mutableStateOf(false) }
    var probeResults by remember { mutableStateOf<List<LeEndpointProbeResult>>(emptyList()) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    probing = true
                    scope.launch {
                        val res = LawEnforcementAuditEngine.runOversightEndpointProbes(transport)
                        probeResults = res
                        probing = false
                        onBanner("${res.count { it.ok }}/${res.size} oversight portals reachable.")
                    }
                },
                enabled = !probing,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("le_probe_portals_btn"),
            ) {
                Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (probing) "Checking Public Oversight Portals..." else "Check Official Oversight Portals")
            }
            probeResults.forEach { p ->
                val color = if (p.ok) brand.emerald else brand.amber
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (p.ok) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                        contentDescription = if (p.ok) "Reachable" else "Unreachable",
                        tint = color,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text(p.detail, style = MaterialTheme.typography.labelSmall, color = color)
                    }
                }
            }
        }
    }

    LawEnforcementAuditEngine.officialOversightLinks.forEach { link ->
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, brand.cardBorder),
            onClick = { onOpenUrl(link.url) },
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize(),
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

@Composable
private fun NumField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}
