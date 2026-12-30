package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BusinessDepartment
import com.example.data.model.BusinessHubSection
import com.example.data.model.BusinessLifecycleState
import com.example.data.model.OnchainDeploymentRecord
import com.example.nexus.MuseBusinessOpsUiState
import com.example.nexus.UccArticle3DraftInput
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

fun LazyListScope.bizOverviewBiSection(
    state: MuseBusinessOpsUiState,
    onGenerateAiBrief: (String) -> Unit,
    onSelectSection: (BusinessHubSection) -> Unit,
    onStartWorkflow: (String, String) -> Unit,
) {
    item(key = "overview_hero_kpis") {
        val brand = LocalAnikaBrandColors.current
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_overview_kpi_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ANIKA INC · ENTERPRISE OPERATIONS & BI (SEC 42 / 48)",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.cyan,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Owner: Leonard Garcia · Identity: \"The future is now\" · Base 8453",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BizMetricTile(
                        label = "Tools Operational",
                        value = "${state.kpis.operationalToolsCount}/${state.kpis.totalToolsCount}",
                        tag = "ACTUAL",
                        modifier = Modifier.weight(1f),
                    )
                    BizMetricTile(
                        label = "Reused ANIKA Tools",
                        value = "${state.kpis.reusedExistingEngineCount}",
                        tag = "VERIFIED",
                        modifier = Modifier.weight(1f),
                    )
                    BizMetricTile(
                        label = "Unlocked IP Value",
                        value = "$${String.format(Locale.US, "%,.0f", state.kpis.totalDeclaredIpValueUsd)}",
                        tag = "OWNER",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BizMetricTile(
                        label = "Cash (Ledger ACTUAL)",
                        value = "$${String.format(Locale.US, "%,.2f", state.financials.actualCashCents / 100.0)}",
                        tag = "ACTUAL",
                        modifier = Modifier.weight(1f),
                    )
                    BizMetricTile(
                        label = "Receivables (AR)",
                        value = "$${String.format(Locale.US, "%,.2f", state.financials.accountsReceivableCents / 100.0)}",
                        tag = "ACTUAL",
                        modifier = Modifier.weight(1f),
                    )
                    BizMetricTile(
                        label = "Est. Tax Liability",
                        value = "$${String.format(Locale.US, "%,.2f", state.financials.estimatedTaxLiabilityCents / 100.0)}",
                        tag = "ESTIMATED",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSelectSection(BusinessHubSection.TOOL_CENTER) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_open_tool_center_btn"),
                    ) { Text("Tool Center (343)") }
                    OutlinedButton(
                        onClick = { onStartWorkflow("NEW_BUSINESS_FORMATION", "ANIKA Entity Formation Check") },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_quick_formation_wf_btn"),
                    ) { Text("Run Formation WF") }
                }
            }
        }
    }

    item(key = "overview_ai_decision_support") {
        var topicInput by remember { mutableStateOf("Q4 Treasury Liquidity, Corporate Filings & Revenue Mix") }
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_ai_brief_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "GEMINI EXECUTIVE DECISION SUPPORT (SEC 42)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it },
                    label = { Text("Decision / Risk Topic") },
                    modifier = Modifier.fillMaxWidth().testTag("biz_ai_topic_input"),
                )
                Button(
                    onClick = { onGenerateAiBrief(topicInput) },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_generate_ai_brief_btn"),
                ) {
                    Text("Generate Executive Brief (Firebase AI Logic)")
                }
                state.latestAiBrief?.let { brief ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${brief.title} (${brief.modelUsed})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Recommendation: ${brief.recommendation}", style = MaterialTheme.typography.bodySmall)
                            Text("Risk Flags: ${brief.riskFlags}", style = MaterialTheme.typography.bodySmall)
                            Text("Next Step: ${brief.nextAction}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    item(key = "overview_missing_records") {
        Card(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("HONEST SYSTEM READINESS & CREDENTIAL GAPS (SEC 47/48)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                state.financials.missingRecordsNotes.forEach { note ->
                    Text("• $note", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

fun LazyListScope.bizToolCenterSection(
    state: MuseBusinessOpsUiState,
    onSelectDepartmentFilter: (BusinessDepartment?) -> Unit,
    onSelectLifecycleFilter: (BusinessLifecycleState?) -> Unit,
    onUpdateSearchQuery: (String) -> Unit,
    onDiscoverOrCreateTool: (String, String, BusinessDepartment) -> Unit,
    onAdvanceToolLifecycle: (String, Boolean) -> Unit,
    onExecuteTool: (String, String) -> Unit,
) {
    item(key = "tool_discovery_bar") {
        var newToolName by remember { mutableStateOf("") }
        var newToolDesc by remember { mutableStateOf("") }
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_tool_discovery_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("UNIVERSAL BUSINESS TOOL CENTER & DISCOVERY (SEC 30 / 47)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = state.toolSearchQuery,
                    onValueChange = onUpdateSearchQuery,
                    label = { Text("Search ${state.tools.size} Tools by ID, Name, Engine, or Dept") },
                    modifier = Modifier.fillMaxWidth().testTag("biz_tool_search_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = state.selectedDepartmentFilter == null,
                        onClick = { onSelectDepartmentFilter(null) },
                        label = { Text("All 15 Depts (${state.tools.size})") },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                    BusinessDepartment.entries.forEach { dept ->
                        FilterChip(
                            selected = state.selectedDepartmentFilter == dept,
                            onClick = { onSelectDepartmentFilter(dept) },
                            label = { Text("S${dept.sectionNumber} ${dept.shortCode}") },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("biz_dept_filter_${dept.shortCode.lowercase()}"),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = state.selectedLifecycleFilter == null,
                        onClick = { onSelectLifecycleFilter(null) },
                        label = { Text("All States") },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                    listOf(
                        BusinessLifecycleState.TESTED_OPERATIONAL,
                        BusinessLifecycleState.ALREADY_IMPLEMENTED,
                        BusinessLifecycleState.BLOCKED_CREDENTIALS,
                        BusinessLifecycleState.BLOCKED_PROVIDER,
                    ).forEach { ls ->
                        FilterChip(
                            selected = state.selectedLifecycleFilter == ls,
                            onClick = { onSelectLifecycleFilter(ls) },
                            label = { Text(ls.label) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                OutlinedTextField(
                    value = newToolName,
                    onValueChange = { newToolName = it },
                    label = { Text("Discover or Register Tool Name (Reuse-First Check)") },
                    modifier = Modifier.fillMaxWidth().testTag("biz_new_tool_name_input"),
                )
                OutlinedTextField(
                    value = newToolDesc,
                    onValueChange = { newToolDesc = it },
                    label = { Text("Capability Description") },
                    modifier = Modifier.fillMaxWidth().testTag("biz_new_tool_desc_input"),
                )
                Button(
                    onClick = {
                        if (newToolName.isNotBlank()) {
                            onDiscoverOrCreateTool(
                                newToolName,
                                newToolDesc.ifBlank { "Enterprise operational capability" },
                                state.selectedDepartmentFilter ?: BusinessDepartment.TOOL_CENTER,
                            )
                            newToolName = ""
                            newToolDesc = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_discover_register_tool_btn"),
                ) {
                    Text("Inspect Existing & Register Tool")
                }
            }
        }
    }

    val q = state.toolSearchQuery.trim()
    val filteredTools = state.tools.filter { tool ->
        val matchesDept = state.selectedDepartmentFilter == null || tool.department == state.selectedDepartmentFilter.name
        val matchesState = state.selectedLifecycleFilter == null || tool.lifecycleState == state.selectedLifecycleFilter.name
        val matchesQ = q.isBlank() ||
            tool.toolId.contains(q, ignoreCase = true) ||
            tool.name.contains(q, ignoreCase = true) ||
            tool.description.contains(q, ignoreCase = true) ||
            tool.reuseTargetEngine.contains(q, ignoreCase = true)
        matchesDept && matchesState && matchesQ
    }

    items(items = filteredTools, key = { it.toolId }) { tool ->
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_tool_card_${tool.toolId}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("S${tool.sectionNumber}.${tool.toolOrderInSection} · ${tool.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(tool.operationalStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Text(tool.description, style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "ID: ${tool.toolId} | Stage: ${tool.lifecycleStage} | Perm: ${tool.requiredPermission}" +
                        if (tool.reuseTargetEngine.isNotBlank()) " | Reuses: ${tool.reuseTargetEngine}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (tool.executionCount > 0) {
                    Text("Runs: ${tool.executionCount} · Last: ${tool.lastOutputSummary}", style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onExecuteTool(tool.toolId, "") },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_exec_tool_${tool.toolId}"),
                    ) { Text("Run") }
                    OutlinedButton(
                        onClick = { onAdvanceToolLifecycle(tool.toolId, true) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_advance_tool_${tool.toolId}"),
                    ) { Text("Next Stage") }
                }
            }
        }
    }
}

fun LazyListScope.bizFormationLegalGovSection(
    state: MuseBusinessOpsUiState,
    onCreateFiling: (String, String, String, String, String, Double, Boolean) -> Unit,
    onApproveFiling: (String) -> Unit,
    onRecordFilingSubmission: (String, String) -> Unit,
    onConfirmAgencyReceipt: (String, String) -> Unit,
    onCreateContract: (String, String, String, Double, String) -> Unit,
    onAdvanceContract: (String, Boolean) -> Unit,
    onchainDeployments: List<OnchainDeploymentRecord> = emptyList(),
    linkedWalletAddress: String? = null,
    ethUsdPrice: Double = 2500.0,
    onDispatchUccLiveTx: (
        UccArticle3DraftInput,
        String,
        String,
        String,
        String,
        Double,
        String,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onToggleUccMaturityMonitor: (Boolean) -> Unit = {},
    onScanUccMaturitiesNow: () -> Unit = {},
    onUccCalendarSynced: (String?, String) -> Unit = { _, _ -> },
    onOpenUccConnect: () -> Unit = {},
    onOpenConstitutionalAuditLog: () -> Unit = {},
) {
    item(key = "formation_new_filing") {
        var filingType by remember { mutableStateOf("Annual Report & Good Standing Prep") }
        var jurisdiction by remember { mutableStateOf("Washington (WA)") }
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_formation_creator_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CORPORATE FORMATION & AGENCY FILINGS (SEC 31 & 33)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("Strictly separates Local Prep -> Owner Approval -> Portal Submission -> Official Agency Docket.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = filingType,
                    onValueChange = { filingType = it },
                    label = { Text("Filing Title / Form") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = jurisdiction,
                    onValueChange = { jurisdiction = it },
                    label = { Text("Jurisdiction") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onCreateFiling("ANIKA INCORPORATED", "C-CORP", jurisdiction, "Secretary of State", filingType, 70.0, false)
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_prepare_filing_btn"),
                ) { Text("Prepare Local Filing Packet") }
            }
        }
    }

    items(items = state.filings, key = { it.filingId }) { filing ->
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_filing_card_${filing.filingId}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${filing.filingType} · ${filing.agencyName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${filing.entityName} (${filing.entityStructure}, ${filing.jurisdiction}) · Fee $${filing.filingFeeUsd}", style = MaterialTheme.typography.bodySmall)
                Text("Status: ${filing.apiOrPortalStatus} | Prepared=${filing.documentPrepared} | Approved=${filing.ownerApproved} | Submitted=${filing.submittedExternal} | AgencyConfirmed=${filing.agencyConfirmed}", style = MaterialTheme.typography.labelSmall)
                Text("Evidence: ${filing.evidenceRef} | Portal: ${filing.agencyUrl}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!filing.ownerApproved) {
                        Button(
                            onClick = { onApproveFiling(filing.filingId) },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_approve_filing_${filing.filingId}"),
                        ) { Text("Owner Approve") }
                    } else if (!filing.submittedExternal) {
                        Button(
                            onClick = { onRecordFilingSubmission(filing.filingId, "PORTAL-SUB-${filing.filingId}") },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_submit_filing_${filing.filingId}"),
                        ) { Text("Log Portal Receipt") }
                    } else if (!filing.agencyConfirmed) {
                        Button(
                            onClick = { onConfirmAgencyReceipt(filing.filingId, "OFFICIAL-DOCKET-${filing.filingId}") },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("biz_confirm_filing_${filing.filingId}"),
                        ) { Text("Confirm Agency Docket") }
                    }
                }
            }
        }
    }

    item(key = "open_ucc_connect_bridge_card") {
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_open_ucc_connect_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("META MUSE 6.2 · UCC PROVIDER INTEGRATION HUB", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Connect UCC-1/UCC-3 collateral filings & debtor searches to WA DOL XML, GA GSCCCA Web Service, NY DOS 2025 XML, and Commercial Providers via UCC Connect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onOpenUccConnect,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_open_ucc_connect_btn"),
                ) {
                    Text("Open UCC Connect Provider Hub")
                }
            }
        }
    }

    item(key = "legal_ucc_article_3") {
        UccArticle3Panel(
            onStageUccContract = onCreateContract,
            trackedContracts = state.contracts,
            trackedOnchainTxs = onchainDeployments,
            linkedWalletAddress = linkedWalletAddress,
            ethUsdPrice = ethUsdPrice,
            onAdvanceContract = onAdvanceContract,
            onDispatchLiveTx = onDispatchUccLiveTx,
            autoMaturityMonitorEnabled = state.uccMaturityMonitorEnabled,
            calendarSyncedContractIds = state.uccCalendarSyncedContractIds,
            lastMaturityScanSummary = state.uccLastMaturityScanSummary,
            onToggleAutoMaturityMonitor = onToggleUccMaturityMonitor,
            onScanMaturitiesNow = onScanUccMaturitiesNow,
            onCalendarSynced = onUccCalendarSynced,
        )
    }

    item(key = "ucc_doing_business_toolkit") {
        UccBusinessToolkitPanel(
            onStageContract = onCreateContract,
        )
    }

    item(key = "official_channel_connectors") {
        OfficialChannelsPanel()
    }

    item(key = "fed_oversight_tools") {
        FedOversightPanel()
    }

    item(key = "civic_action_tools") {
        CivicActionPanel()
    }

    item(key = "fed_audit_workbench") {
        FedAuditPanel(onOpenFullAuditLog = onOpenConstitutionalAuditLog)
    }

    item(key = "treasury_and_fed_channels") {
        TreasuryAndFedChannelsPanel()
    }

    item(key = "legal_new_contract") {
        var contractTitle by remember { mutableStateOf("Master IP & AI Licensing Agreement") }
        var counterparty by remember { mutableStateOf("Pacific Media Partners LLC") }
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_contract_creator_card"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("LEGAL & CONTRACT LIFECYCLE SUITE (SEC 32)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = contractTitle,
                    onValueChange = { contractTitle = it },
                    label = { Text("Contract Title") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = counterparty,
                    onValueChange = { counterparty = it },
                    label = { Text("Counterparty Legal Name") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onCreateContract("IP Licensing Agreement", contractTitle, counterparty, 8500.0, "Deliver Masters,Net-30 Remittance")
                    },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_create_contract_btn"),
                ) { Text("Draft New Contract") }
            }
        }
    }

    items(items = state.contracts, key = { it.contractId }) { contract ->
        Card(
            modifier = Modifier.fillMaxWidth().testTag("biz_contract_card_${contract.contractId}"),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${contract.title} (${contract.contractType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Counterparty: ${contract.counterpartyName} · Value $${contract.valueUsd} · Risk ${contract.riskScore}/100", style = MaterialTheme.typography.bodySmall)
                Text("Stage: ${contract.lifecycleStage} | OwnerApproved=${contract.ownerApproved} | E-Sign: ${contract.eSignatureProviderStatus}", style = MaterialTheme.typography.labelSmall)
                if (contract.signedDigestSha256.isNotBlank()) {
                    Text("SHA-256: ${contract.signedDigestSha256.take(24)}…", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                }
                Button(
                    onClick = { onAdvanceContract(contract.contractId, true) },
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("biz_advance_contract_${contract.contractId}"),
                ) { Text("Approve & Advance Contract Stage") }
            }
        }
    }
}

@Composable
internal fun BizMetricTile(
    label: String,
    value: String,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(tag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
