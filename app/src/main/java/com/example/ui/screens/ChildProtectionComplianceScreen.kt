package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.ucc.ChildControlEvaluation
import com.example.ucc.ChildControlStatus
import com.example.ucc.ChildLaborPenaltyTier
import com.example.ucc.ChildProtectionComplianceEngine
import com.example.ucc.ChildProtectionTab
import com.example.ucc.FederalAwardFilter
import com.example.ucc.FederalAwardSearchResult
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.UccHttpTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildProtectionComplianceScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
) {
    BackHandler { onNavigateBack() }

    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(ChildProtectionTab.FUNDING_AUDIT) }
    var orgQuery by remember { mutableStateOf("") }
    var awardFilter by remember { mutableStateOf(FederalAwardFilter.CONTRACTS_AND_GRANTS) }
    var isSearching by remember { mutableStateOf(false) }
    var searchResult by remember { mutableStateOf<FederalAwardSearchResult?>(null) }

    var evaluations by remember { mutableStateOf<Map<String, ChildControlEvaluation>>(emptyMap()) }
    var selectedTier by remember { mutableStateOf(ChildLaborPenaltyTier.STANDARD) }
    var violationCountInput by remember { mutableStateOf("1") }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val totalFundingAtRisk = remember(searchResult) { searchResult?.totalAwardAmountUsd ?: 0.0 }
    val penaltyEstimate = remember(selectedTier, violationCountInput, totalFundingAtRisk) {
        ChildProtectionComplianceEngine.computeChildLaborPenalty(
            tier = selectedTier,
            violationCount = violationCountInput.toIntOrNull() ?: 1,
            federalFundingAtRiskUsd = totalFundingAtRisk,
        )
    }

    val flaggedCount = remember(evaluations) {
        evaluations.values.count { it.status == ChildControlStatus.VIOLATION_FLAG }
    }
    val compliantCount = remember(evaluations) {
        evaluations.values.count { it.status == ChildControlStatus.COMPLIANT }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("child_protection_compliance_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Child Protection & Federal Awards",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "FAR 52.222-50 · TVPA · FLSA § 212 · Tariff Act § 307",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("cp_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val contentMaxWidth = if (maxWidth >= 840.dp) 960.dp else maxWidth

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = contentMaxWidth)
                    .align(Alignment.TopCenter)
                    .testTag("cp_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "cp_disclaimer") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.amberContainer.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = ChildProtectionComplianceEngine.DISCLAIMER,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                item(key = "cp_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ChildProtectionTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                ChildProtectionTab.FUNDING_AUDIT -> Icons.Filled.AccountBalance
                                ChildProtectionTab.REGULATION_CHECK -> Icons.Filled.Policy
                                ChildProtectionTab.PENALTIES_REMEDIES -> Icons.Filled.Gavel
                                ChildProtectionTab.REPORT_CHANNELS -> Icons.Filled.Report
                            }
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(tab.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = brand.cyanContainer,
                                    selectedLabelColor = brand.cyan,
                                    selectedLeadingIconColor = brand.cyan,
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag(tab.tag),
                            )
                        }
                    }
                }

                item(key = "cp_banner") {
                    AnimatedVisibility(visible = statusBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = brand.cyanContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                when (activeTab) {
                    ChildProtectionTab.FUNDING_AUDIT -> {
                        item(key = "cp_search_card") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Screen Federal Contracts & Grants (USAspending.gov)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Live zero-key lookup identifying federal incentives, contracts, and grants tied to any company or organization. Flags awards >= \$700K subject to FAR 52.222-50/56 anti-trafficking compliance plans.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedTextField(
                                        value = orgQuery,
                                        onValueChange = { orgQuery = it },
                                        label = { Text("Company, contractor, or organization name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("cp_org_input"),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        FederalAwardFilter.entries.forEach { flt ->
                                            FilterChip(
                                                selected = awardFilter == flt,
                                                onClick = { awardFilter = flt },
                                                label = { Text(flt.label) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            if (!isSearching) {
                                                scope.launch {
                                                    isSearching = true
                                                    searchResult = ChildProtectionComplianceEngine.searchFederalAwards(orgQuery, awardFilter, transport)
                                                    isSearching = false
                                                }
                                            }
                                        },
                                        enabled = !isSearching,
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cp_search_btn"),
                                    ) {
                                        if (isSearching) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Querying USAspending.gov…")
                                        } else {
                                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Screen Federal Funding & Awards")
                                        }
                                    }

                                    searchResult?.let { res ->
                                        Text(
                                            text = if (res.success) "${res.summary} (HTTP ${res.httpStatusCode})" else "Error: ${res.summary} — ${res.errorMessage.orEmpty()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (res.success) brand.emerald else MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }

                        searchResult?.awards?.let { awards ->
                            items(items = awards, key = { "award_${it.awardId}" }) { award ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(
                                        1.dp,
                                        if (award.triggersFar5222250PlanThreshold) brand.amber.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("cp_award_${award.awardId}"),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(award.recipientName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            Text(
                                                text = ChildProtectionComplianceEngine.formatUsd(award.awardAmountUsd),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = brand.cyan,
                                            )
                                        }
                                        Text("${award.awardType} · ${award.awardingAgency}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text("Award ID: ${award.awardId} · Start: ${award.startDate.ifBlank { "N/A" }}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (award.triggersFar5222250PlanThreshold) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = brand.amber, modifier = Modifier.size(15.dp))
                                                Text(
                                                    text = ">= \$700K: Subject to FAR 52.222-50(h) & 52.222-56 compliance plan review (if non-COTS foreign performance).",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = brand.amber,
                                                )
                                            }
                                        } else if (award.isGrantAward) {
                                            Text(
                                                text = "Grant/Coop: Subject to TVPA 22 U.S.C. § 7104(g) termination & 2 CFR § 200.113 disclosure.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = brand.violet,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ChildProtectionTab.REGULATION_CHECK -> {
                        item(key = "cp_controls_header") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("10-Control Anti-Trafficking & Child Labor Audit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ToolkitMetricTile("CONTROLS", "${ChildProtectionComplianceEngine.complianceControls.size}", brand.cyan, Modifier.weight(1f))
                                        ToolkitMetricTile("COMPLIANT", "$compliantCount", brand.emerald, Modifier.weight(1f))
                                        ToolkitMetricTile("FLAGGED", "$flaggedCount", MaterialTheme.colorScheme.error, Modifier.weight(1f))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                val pkt = ChildProtectionComplianceEngine.exportEnforcementReferralPacket(
                                                    organizationName = orgQuery.ifBlank { searchResult?.awards?.firstOrNull()?.recipientName.orEmpty() },
                                                    awards = searchResult?.awards.orEmpty(),
                                                    evaluations = evaluations,
                                                    penaltyEstimate = penaltyEstimate,
                                                )
                                                copyCpText(context, "Anti-Trafficking Referral Packet", pkt)
                                                statusBanner = "Copied SHA-256 enforcement referral draft."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cp_copy_packet_btn"),
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copy Referral")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val pkt = ChildProtectionComplianceEngine.exportEnforcementReferralPacket(
                                                    organizationName = orgQuery.ifBlank { searchResult?.awards?.firstOrNull()?.recipientName.orEmpty() },
                                                    awards = searchResult?.awards.orEmpty(),
                                                    evaluations = evaluations,
                                                    penaltyEstimate = penaltyEstimate,
                                                )
                                                shareCpText(context, "Federal Funding & Anti-Trafficking Referral", pkt)
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cp_share_packet_btn"),
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share")
                                        }
                                    }
                                }
                            }
                        }

                        items(items = ChildProtectionComplianceEngine.complianceControls, key = { it.id }) { ctl ->
                            val current = evaluations[ctl.id] ?: ChildControlEvaluation()
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(
                                    1.dp,
                                    when (current.status) {
                                        ChildControlStatus.COMPLIANT -> brand.emerald.copy(alpha = 0.5f)
                                        ChildControlStatus.VIOLATION_FLAG -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("cp_ctl_${ctl.id}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text("${ctl.code} · ${ctl.title}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(ctl.citation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(ctl.requirement, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Enforcement: ${ctl.federalConsequence}", style = MaterialTheme.typography.labelSmall, color = brand.amber)
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(ChildControlStatus.COMPLIANT, ChildControlStatus.VIOLATION_FLAG, ChildControlStatus.NOT_APPLICABLE).forEach { st ->
                                            FilterChip(
                                                selected = current.status == st,
                                                onClick = { evaluations = evaluations + (ctl.id to current.copy(status = st)) },
                                                label = { Text(st.label) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = current.evidenceNote,
                                        onValueChange = { note -> evaluations = evaluations + (ctl.id to current.copy(evidenceNote = note)) },
                                        label = { Text("Evidence / source note (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    ChildProtectionTab.PENALTIES_REMEDIES -> {
                        item(key = "cp_penalty_card") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("FLSA Child Labor Penalty & Debarment Estimator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ChildLaborPenaltyTier.entries.forEach { tier ->
                                            FilterChip(
                                                selected = selectedTier == tier,
                                                onClick = { selectedTier = tier },
                                                label = { Text(tier.label) },
                                                modifier = Modifier.minimumInteractiveComponentSize().testTag(tier.tag),
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = violationCountInput,
                                        onValueChange = { violationCountInput = it.filter(Char::isDigit).take(4) },
                                        label = { Text("Number of affected minors / violations") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("cp_violation_count_input"),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                                        modifier = Modifier.fillMaxWidth().testTag("cp_penalty_output"),
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text("ESTIMATED STATUTORY MAXIMUM (2025/2026 DOL)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                            Text(
                                                text = ChildProtectionComplianceEngine.formatUsd(penaltyEstimate.estimatedMaxTotalUsd),
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "${penaltyEstimate.violationCount} × ${ChildProtectionComplianceEngine.formatUsd(penaltyEstimate.perViolationCapUsd)} · ${selectedTier.citation}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                            )
                                            if (penaltyEstimate.federalFundingAtRiskUsd > 0.0) {
                                                Text(
                                                    text = "Linked Federal Awards Potentially at Risk: ${ChildProtectionComplianceEngine.formatUsd(penaltyEstimate.federalFundingAtRiskUsd)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = brand.amber,
                                                )
                                            }
                                            penaltyEstimate.remediesTriggered.forEach { remedy ->
                                                Text("• $remedy", style = MaterialTheme.typography.bodySmall)
                                            }
                                            Text(penaltyEstimate.disclaimer, style = MaterialTheme.typography.labelSmall, color = brand.amber)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ChildProtectionTab.REPORT_CHANNELS -> {
                        items(items = ChildProtectionComplianceEngine.reportingChannels, key = { it.id }) { ch ->
                            val isUrgent = ch.category.startsWith("URGENT")
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(
                                    1.dp,
                                    if (isUrgent) MaterialTheme.colorScheme.error.copy(alpha = 0.7f) else brand.cyan.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("cp_report_${ch.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        text = ch.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isUrgent) MaterialTheme.colorScheme.error else brand.cyan,
                                    )
                                    Text(ch.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(ch.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    ch.phoneDisplay?.let {
                                        Text(it, style = MaterialTheme.typography.labelMedium, fontFamily = FontFamily.Monospace, color = brand.emerald)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (!ch.phoneDial.isNullOrBlank()) {
                                            Button(
                                                onClick = { dialCpNumber(context, ch.phoneDial) },
                                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Call")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { openCpHttps(context, ch.portalUrl) },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Open Portal")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "cp_bottom_spacer") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

private fun copyCpText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareCpText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, subject).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}

private fun dialCpNumber(context: Context, digits: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}

private fun openCpHttps(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}
