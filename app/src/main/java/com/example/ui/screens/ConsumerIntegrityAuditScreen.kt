package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.nexus.AuditCheckStatus
import com.example.nexus.ConsumerIntegrityTab
import com.example.nexus.ConsumerIntegrityUiState
import com.example.nexus.EvidentiaryAttributionExhibit
import com.example.nexus.MarketplaceConductCheckItem
import com.example.nexus.OperationalResponseState
import com.example.nexus.VcRuleCode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsumerIntegrityAuditScreen(
    state: ConsumerIntegrityUiState,
    onSelectTab: (ConsumerIntegrityTab) -> Unit,
    onDismissBanner: () -> Unit,
    onNavigateBack: () -> Unit,
    onCycleConductStatus: (String) -> Unit,
    onAddConductCheck: (String, String, String) -> Unit,
    onRecordExhibit: (String, String, String, String, String) -> Unit,
    onScanForVcViolations: (String) -> Unit,
    onLogManualVcViolation: (VcRuleCode, String) -> Unit,
    onToggleRemediationControl: (String) -> Unit,
    onFormatThreeStateResponse: (OperationalResponseState, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("consumer_integrity_audit_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Consumer Integrity & VC Audit",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = state.statutoryAnchor,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("consumer_audit_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Compact Statutory & Violation Summary Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AuditSummaryMetric(
                        label = "FLAGGED",
                        value = "${state.flaggedConductCount}",
                        isAlert = state.flaggedConductCount > 0,
                        modifier = Modifier.testTag("audit_flagged_metric"),
                    )
                    AuditSummaryMetric(
                        label = "EXHIBITS",
                        value = "${state.exhibits.size}",
                        isAlert = false,
                        modifier = Modifier.testTag("audit_exhibits_metric"),
                    )
                    AuditSummaryMetric(
                        label = "VC CLOCK",
                        value = "${state.totalVcViolations}",
                        isAlert = state.totalVcViolations > 0,
                        modifier = Modifier.testTag("audit_vc_metric"),
                    )
                    AuditSummaryMetric(
                        label = "REMEDIATED",
                        value = "${state.implementedRemediationCount}/${state.remediationControls.size}",
                        isAlert = false,
                        modifier = Modifier.testTag("audit_remediated_metric"),
                    )
                }
            }

            state.lastScanResultBanner?.let { banner ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("consumer_audit_banner"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            )
                        }
                        IconButton(onClick = onDismissBanner) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss Banner")
                        }
                    }
                }
            }

            ScrollableTabRow(
                selectedTabIndex = state.activeTab.ordinal,
                edgePadding = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("consumer_audit_tabs_row"),
            ) {
                ConsumerIntegrityTab.values().forEach { tab ->
                    Tab(
                        selected = state.activeTab == tab,
                        onClick = { onSelectTab(tab) },
                        text = {
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                        },
                        icon = {
                            when (tab) {
                                ConsumerIntegrityTab.PART_1_CONDUCT -> Icon(Icons.Filled.Gavel, contentDescription = null)
                                ConsumerIntegrityTab.PART_2_ATTRIBUTION -> Icon(Icons.Filled.Fingerprint, contentDescription = null)
                                ConsumerIntegrityTab.VIOLATION_CLOCK -> Icon(Icons.Filled.Timer, contentDescription = null)
                                ConsumerIntegrityTab.REMEDIATION_STANDARDS -> Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                            }
                        },
                        modifier = Modifier.testTag("consumer_tab_${tab.name.lowercase()}"),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
            ) {
                when (state.activeTab) {
                    ConsumerIntegrityTab.PART_1_CONDUCT -> Part1ConductAuditTab(
                        statutoryAnchor = state.statutoryAnchor,
                        checks = state.conductChecks,
                        onCycleStatus = onCycleConductStatus,
                        onAddCheck = onAddConductCheck,
                    )
                    ConsumerIntegrityTab.PART_2_ATTRIBUTION -> Part2EvidentiaryAttributionTab(
                        exhibits = state.exhibits,
                        onRecordExhibit = onRecordExhibit,
                    )
                    ConsumerIntegrityTab.VIOLATION_CLOCK -> ViolationClockProtocolTab(
                        vcEvents = state.vcEvents,
                        onScanText = onScanForVcViolations,
                        onLogManualViolation = onLogManualVcViolation,
                    )
                    ConsumerIntegrityTab.REMEDIATION_STANDARDS -> RemediationStandardsTab(
                        controls = state.remediationControls,
                        formattedOutput = state.formattedThreeStateOutput,
                        onToggleControl = onToggleRemediationControl,
                        onFormatResponse = onFormatThreeStateResponse,
                    )
                }
            }
        }
    }
}

@Composable
private fun AuditSummaryMetric(
    label: String,
    value: String,
    isAlert: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (isAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            ),
        )
    }
}

@Composable
fun Part1ConductAuditTab(
    statutoryAnchor: String,
    checks: List<MarketplaceConductCheckItem>,
    onCycleStatus: (String) -> Unit,
    onAddCheck: (String, String, String) -> Unit,
) {
    var categoryInput by rememberSaveable { mutableStateOf("") }
    var titleInput by rememberSaveable { mutableStateOf("") }
    var riskInput by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("part1_conduct_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Part 1: Marketplace Conduct Audit",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Anchor: $statutoryAnchor — tracks post-adoption feature gating, silent model deprecation, quota resets, and runtime capability parity.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    )
                }
            }
        }

        items(checks, key = { it.checkId }) { item ->
            val statusBg = when (item.status) {
                AuditCheckStatus.PASS -> MaterialTheme.colorScheme.primaryContainer
                AuditCheckStatus.FLAGGED -> MaterialTheme.colorScheme.errorContainer
                AuditCheckStatus.PENDING_REVIEW -> MaterialTheme.colorScheme.secondaryContainer
            }
            val statusFg = when (item.status) {
                AuditCheckStatus.PASS -> MaterialTheme.colorScheme.onPrimaryContainer
                AuditCheckStatus.FLAGGED -> MaterialTheme.colorScheme.onErrorContainer
                AuditCheckStatus.PENDING_REVIEW -> MaterialTheme.colorScheme.onSecondaryContainer
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("conduct_card_${item.checkId}"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${item.checkId} • ${item.category}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Surface(shape = RoundedCornerShape(6.dp), color = statusBg) {
                            Text(
                                text = item.status.label,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("conduct_status_${item.checkId}"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = statusFg,
                                ),
                            )
                        }
                    }

                    Text(
                        text = item.controlTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = item.ftcSection5Risk,
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    )
                    Text(
                        text = "Audit Note: ${item.auditNote}",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface),
                    )

                    FilledTonalButton(
                        onClick = { onCycleStatus(item.checkId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("cycle_conduct_${item.checkId}"),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Cycle Audit Status (Flagged / Review / Pass)", fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Add Conduct Audit Control",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    OutlinedTextField(
                        value = categoryInput,
                        onValueChange = { categoryInput = it },
                        label = { Text("Category (e.g. Quota Mechanics)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("conduct_category_input"),
                    )
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Control Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("conduct_title_input"),
                    )
                    OutlinedTextField(
                        value = riskInput,
                        onValueChange = { riskInput = it },
                        label = { Text("Section 5 Risk / Finding") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("conduct_risk_input"),
                    )
                    Button(
                        onClick = {
                            onAddCheck(categoryInput, titleInput, riskInput)
                            categoryInput = ""
                            titleInput = ""
                            riskInput = ""
                        },
                        enabled = titleInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_conduct_check_button"),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Part 1 Conduct Check", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun Part2EvidentiaryAttributionTab(
    exhibits: List<EvidentiaryAttributionExhibit>,
    onRecordExhibit: (String, String, String, String, String) -> Unit,
) {
    var product by rememberSaveable { mutableStateOf("Google AI Studio Build") }
    var modelId by rememberSaveable { mutableStateOf("models/gemini-4-hydrogen") }
    var accountTier by rememberSaveable { mutableStateOf("Developer Tier") }
    var payloadInput by rememberSaveable { mutableStateOf("") }
    var responseInput by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("part2_exhibits_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Part 2: Evidentiary Attribution Builder",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Captures Exhibit ID, Product, Model ID, Account Tier, UTC Timestamp, SHA-256 Invocation Payload, and Raw Response Artifact.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    )
                    OutlinedTextField(
                        value = product,
                        onValueChange = { product = it },
                        label = { Text("Product") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("exhibit_product_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = modelId,
                            onValueChange = { modelId = it },
                            label = { Text("Model Identifier") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("exhibit_model_input"),
                        )
                        OutlinedTextField(
                            value = accountTier,
                            onValueChange = { accountTier = it },
                            label = { Text("Account Tier") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("exhibit_tier_input"),
                        )
                    }
                    OutlinedTextField(
                        value = payloadInput,
                        onValueChange = { payloadInput = it },
                        label = { Text("Invocation Payload (hashed via SHA-256)") },
                        modifier = Modifier.fillMaxWidth().testTag("exhibit_payload_input"),
                    )
                    OutlinedTextField(
                        value = responseInput,
                        onValueChange = { responseInput = it },
                        label = { Text("Raw Response Artifact") },
                        modifier = Modifier.fillMaxWidth().testTag("exhibit_response_input"),
                    )
                    Button(
                        onClick = {
                            onRecordExhibit(product, modelId, accountTier, payloadInput, responseInput)
                            payloadInput = ""
                            responseInput = ""
                        },
                        enabled = payloadInput.isNotBlank() && responseInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("record_exhibit_button"),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate SHA-256 Exhibit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(exhibits, key = { it.exhibitId }) { exhibit ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exhibit_card_${exhibit.exhibitId}"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${exhibit.exhibitId} • ${exhibit.product}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = exhibit.accountTier,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                    Text(
                        text = "Model: ${exhibit.modelIdentifier} | UTC: ${exhibit.timestampUtc}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "SHA-256 Payload: ${exhibit.sha256InvocationPayload}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                ),
                            )
                            Text(
                                text = "Raw Response: ${exhibit.rawResponseArtifact}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            )
                        }
                    }
                }
            }
        }
    }
}
