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
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import com.example.ucc.BankAuditTab
import com.example.ucc.BankComplianceAuditEngine
import com.example.ucc.BankControlEvaluation
import com.example.ucc.BankControlStatus
import com.example.ucc.CfpbLookupResult
import com.example.ucc.FdicBankRecord
import com.example.ucc.FdicLookupResult
import com.example.ucc.OkHttpUccHttpTransport
import com.example.ucc.PenaltyStatute
import com.example.ucc.PenaltyTier
import com.example.ucc.UccHttpTransport
import com.example.ui.theme.LocalAnikaBrandColors
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankComplianceAuditScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    transport: UccHttpTransport = remember { OkHttpUccHttpTransport() },
) {
    BackHandler { onNavigateBack() }

    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(BankAuditTab.BANK_LOOKUP) }
    var searchQuery by remember { mutableStateOf("Chase") }
    var isSearchingFdic by remember { mutableStateOf(false) }
    var fdicResult by remember { mutableStateOf<FdicLookupResult?>(null) }
    var selectedBank by remember { mutableStateOf<FdicBankRecord?>(null) }

    var isSearchingCfpb by remember { mutableStateOf(false) }
    var cfpbResult by remember { mutableStateOf<CfpbLookupResult?>(null) }

    var selectedStatute by remember { mutableStateOf(PenaltyStatute.FDIA_1818) }
    var selectedTier by remember { mutableStateOf(PenaltyTier.TIER_2) }
    var unitCountInput by remember { mutableStateOf("30") }
    var totalAssetsMillionsInput by remember { mutableStateOf("") }

    var evaluations by remember { mutableStateOf<Map<String, BankControlEvaluation>>(emptyMap()) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val penaltyEstimate = remember(selectedStatute, selectedTier, unitCountInput, totalAssetsMillionsInput, selectedBank) {
        val units = unitCountInput.toIntOrNull() ?: 1
        val assetsUsd = totalAssetsMillionsInput.toDoubleOrNull()?.times(1_000_000.0)
            ?: selectedBank?.assetsThousandsUsd?.times(1_000.0)
        BankComplianceAuditEngine.computePenaltyEstimate(
            statute = selectedStatute,
            tier = selectedTier,
            unitCount = units,
            institutionTotalAssetsUsd = assetsUsd,
        )
    }

    val deficiencyCount = remember(evaluations) {
        evaluations.values.count { it.status == BankControlStatus.DEFICIENCY }
    }
    val passCount = remember(evaluations) {
        evaluations.values.count { it.status == BankControlStatus.PASS }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("bank_compliance_audit_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Bank Audit & Penalty Suite",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "FDIC · CFPB · 12 U.S.C. § 1818(i)(2) · BSA § 5321",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("bank_audit_back_btn"),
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
                    .testTag("bank_audit_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "bank_disclaimer") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.amberContainer.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = BankComplianceAuditEngine.LEGAL_AUTHORITY_DISCLAIMER,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                item(key = "bank_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BankAuditTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                BankAuditTab.BANK_LOOKUP -> Icons.Filled.AccountBalance
                                BankAuditTab.PENALTY_CALC -> Icons.Filled.Calculate
                                BankAuditTab.AUDIT_CHECKLIST -> Icons.Filled.Checklist
                                BankAuditTab.ENFORCEMENT -> Icons.Filled.Gavel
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

                item(key = "bank_banner") {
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
                    BankAuditTab.BANK_LOOKUP -> {
                        item(key = "bank_lookup_card") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Live FDIC BankFind & CFPB Complaint Audit", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        label = { Text("Institution name (e.g. Chase, Wells Fargo, Citi)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("bank_search_input"),
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                if (!isSearchingFdic) {
                                                    scope.launch {
                                                        isSearchingFdic = true
                                                        fdicResult = BankComplianceAuditEngine.searchFdicBanks(searchQuery, transport)
                                                        isSearchingFdic = false
                                                    }
                                                }
                                            },
                                            enabled = !isSearchingFdic,
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bank_fdic_search_btn"),
                                        ) {
                                            if (isSearchingFdic) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                            } else {
                                                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Audit FDIC")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (!isSearchingCfpb) {
                                                    scope.launch {
                                                        isSearchingCfpb = true
                                                        cfpbResult = BankComplianceAuditEngine.searchCfpbComplaints(selectedBank?.name ?: searchQuery, transport)
                                                        isSearchingCfpb = false
                                                    }
                                                }
                                            },
                                            enabled = !isSearchingCfpb,
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bank_cfpb_search_btn"),
                                        ) {
                                            Text(if (isSearchingCfpb) "Loading…" else "CFPB Complaints")
                                        }
                                    }

                                    fdicResult?.let { res ->
                                        Text(
                                            text = if (res.success) "${res.summary} (HTTP ${res.httpStatusCode})" else "Error: ${res.summary} — ${res.errorMessage.orEmpty()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (res.success) brand.emerald else MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }

                        fdicResult?.banks?.let { banks ->
                            items(items = banks, key = { "fdic_${it.cert}" }) { bank ->
                                val isSelected = selectedBank?.cert == bank.cert
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) brand.cyanContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainer,
                                    ),
                                    border = BorderStroke(1.dp, if (isSelected) brand.cyan else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth().testTag("bank_result_${bank.cert}"),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(bank.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            Surface(shape = RoundedCornerShape(6.dp), color = brand.cyanContainer) {
                                                Text(
                                                    text = "CERT ${bank.cert} · ${bank.bkClass}",
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = brand.cyan,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                        Text("${bank.city}, ${bank.state} · Regulator: ${bank.primaryRegulator}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ToolkitMetricTile("ASSETS", BankComplianceAuditEngine.formatMillionsFromThousands(bank.assetsThousandsUsd), brand.cyan, Modifier.weight(1f))
                                            ToolkitMetricTile("DEPOSITS", BankComplianceAuditEngine.formatMillionsFromThousands(bank.depositsThousandsUsd), brand.emerald, Modifier.weight(1f))
                                            ToolkitMetricTile("EQ/ASSET", String.format(Locale.US, "%.1f%%", bank.equityToAssetsPct), brand.amber, Modifier.weight(1f))
                                        }
                                        Text(
                                            text = "Proxy Tier: ${bank.screeningTier} · ROA ${String.format(Locale.US, "%.2f%%", bank.roa)} · ROE ${String.format(Locale.US, "%.2f%%", bank.roe)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    selectedBank = bank
                                                    totalAssetsMillionsInput = String.format(Locale.US, "%.0f", bank.assetsThousandsUsd / 1000.0)
                                                    statusBanner = "Selected ${bank.name} for audit & penalty estimate."
                                                },
                                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                            ) {
                                                Text(if (isSelected) "Selected" else "Select for Audit")
                                            }
                                            OutlinedButton(
                                                onClick = { openBankHttps(context, bank.regulatorUrl) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("File")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        cfpbResult?.let { cRes ->
                            item(key = "cfpb_summary") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth().testTag("bank_cfpb_summary"),
                                ) {
                                    Text(
                                        text = if (cRes.success) cRes.summary else "CFPB Error: ${cRes.summary} (${cRes.errorMessage.orEmpty()})",
                                        modifier = Modifier.padding(12.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (cRes.success) brand.violet else MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                            items(items = cRes.complaints, key = { "cfpb_${it.complaintId}" }) { c ->
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("${c.product} — ${c.issue}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        Text("${c.company} · ${c.dateReceived} · ID #${c.complaintId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (c.companyResponse.isNotBlank()) {
                                            Text("Response: ${c.companyResponse}", style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    BankAuditTab.PENALTY_CALC -> {
                        item(key = "penalty_calc_card") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Federal Statutory Civil Money Penalty (CMP) Estimator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Select statute:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PenaltyStatute.entries.forEach { st ->
                                            FilterChip(
                                                selected = selectedStatute == st,
                                                onClick = { selectedStatute = st },
                                                label = { Text(st.label) },
                                                modifier = Modifier.minimumInteractiveComponentSize().testTag("bank_statute_${st.id.lowercase(Locale.US)}"),
                                            )
                                        }
                                    }
                                    Text(selectedStatute.ruleNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                    Text("Select tier:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PenaltyTier.entries.forEach { tier ->
                                            FilterChip(
                                                selected = selectedTier == tier,
                                                onClick = { selectedTier = tier },
                                                label = { Text(tier.label) },
                                                modifier = Modifier.minimumInteractiveComponentSize().testTag(tier.tag),
                                            )
                                        }
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = unitCountInput,
                                            onValueChange = { unitCountInput = it.filter(Char::isDigit).take(4) },
                                            label = { Text(if (selectedStatute == PenaltyStatute.BSA_5321) "Violations" else "Days") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("bank_penalty_units_input"),
                                        )
                                        OutlinedTextField(
                                            value = totalAssetsMillionsInput,
                                            onValueChange = { totalAssetsMillionsInput = it.filter { c -> c.isDigit() || c == '.' }.take(12) },
                                            label = { Text("Assets (\$M, opt)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("bank_penalty_assets_input"),
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                                        modifier = Modifier.fillMaxWidth().testTag("bank_penalty_output"),
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("ESTIMATED STATUTORY MAXIMUM", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                            Text(
                                                text = BankComplianceAuditEngine.formatUsd(penaltyEstimate.estimatedMaxTotalUsd),
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "${penaltyEstimate.unitCount} ${penaltyEstimate.unitLabel} × ${BankComplianceAuditEngine.formatUsd(penaltyEstimate.effectiveUnitCapUsd)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                            )
                                            Text(penaltyEstimate.citationDetail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(penaltyEstimate.disclaimer, style = MaterialTheme.typography.labelSmall, color = brand.amber)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    BankAuditTab.AUDIT_CHECKLIST -> {
                        item(key = "checklist_summary") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("10-Control Banking Audit & Regulatory Referral Packet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Target: ${selectedBank?.name ?: searchQuery.ifBlank { "Unspecified Bank" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ToolkitMetricTile("CONTROLS", "${BankComplianceAuditEngine.auditControls.size}", brand.cyan, Modifier.weight(1f))
                                        ToolkitMetricTile("PASS", "$passCount", brand.emerald, Modifier.weight(1f))
                                        ToolkitMetricTile("DEFICIENCY", "$deficiencyCount", MaterialTheme.colorScheme.error, Modifier.weight(1f))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                val pkt = BankComplianceAuditEngine.exportReferralPacket(
                                                    bankName = selectedBank?.name ?: searchQuery,
                                                    fdicCert = selectedBank?.cert.orEmpty(),
                                                    primaryRegulator = selectedBank?.primaryRegulator.orEmpty(),
                                                    evaluations = evaluations,
                                                    penaltyEstimate = penaltyEstimate,
                                                )
                                                copyBankText(context, "Bank Referral Packet", pkt)
                                                statusBanner = "Copied SHA-256 hashed referral packet."
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bank_copy_packet_btn"),
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copy Packet")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val pkt = BankComplianceAuditEngine.exportReferralPacket(
                                                    bankName = selectedBank?.name ?: searchQuery,
                                                    fdicCert = selectedBank?.cert.orEmpty(),
                                                    primaryRegulator = selectedBank?.primaryRegulator.orEmpty(),
                                                    evaluations = evaluations,
                                                    penaltyEstimate = penaltyEstimate,
                                                )
                                                shareBankText(context, "Bank Compliance Audit Referral", pkt)
                                            },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bank_share_packet_btn"),
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Share")
                                        }
                                    }
                                }
                            }
                        }

                        items(items = BankComplianceAuditEngine.auditControls, key = { it.id }) { ctl ->
                            val current = evaluations[ctl.id] ?: BankControlEvaluation()
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(
                                    1.dp,
                                    when (current.status) {
                                        BankControlStatus.PASS -> brand.emerald.copy(alpha = 0.5f)
                                        BankControlStatus.DEFICIENCY -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("bank_ctl_${ctl.id}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${ctl.code} · ${ctl.title}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(ctl.citation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(ctl.checkGuidance, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(BankControlStatus.PASS, BankControlStatus.DEFICIENCY, BankControlStatus.NOT_APPLICABLE).forEach { st ->
                                            FilterChip(
                                                selected = current.status == st,
                                                onClick = {
                                                    evaluations = evaluations + (ctl.id to current.copy(status = st))
                                                },
                                                label = { Text(st.label) },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = current.evidenceNote,
                                        onValueChange = { note ->
                                            evaluations = evaluations + (ctl.id to current.copy(evidenceNote = note))
                                        },
                                        label = { Text("Evidence / finding note (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    BankAuditTab.ENFORCEMENT -> {
                        items(items = BankComplianceAuditEngine.regulatorPortals, key = { it.id }) { portal ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("bank_portal_${portal.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(portal.agency, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(portal.scope, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { openBankHttps(context, portal.enforcementUrl) },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Actions / Fines")
                                        }
                                        Button(
                                            onClick = { openBankHttps(context, portal.complaintUrl) },
                                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                        ) {
                                            Text("File / Report")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "bank_bottom_spacer") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

private fun copyBankText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareBankText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, subject).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}

private fun openBankHttps(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }
}
