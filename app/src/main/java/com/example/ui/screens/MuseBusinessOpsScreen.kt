package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BusinessDepartment
import com.example.data.model.BusinessHubSection
import com.example.data.model.BusinessLifecycleState
import com.example.data.model.BusinessRecordType
import com.example.data.model.HighRiskGateType
import com.example.data.model.IncidentSeverity
import com.example.data.model.OnchainDeploymentRecord
import com.example.data.model.RbacAction
import com.example.data.model.RbacRoleCategory
import com.example.nexus.MuseBusinessOpsUiState
import com.example.nexus.UccArticle3DraftInput
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun MuseBusinessOpsScreen(
    state: MuseBusinessOpsUiState,
    onSelectSection: (BusinessHubSection) -> Unit,
    onSelectDepartmentFilter: (BusinessDepartment?) -> Unit,
    onSelectLifecycleFilter: (BusinessLifecycleState?) -> Unit,
    onUpdateSearchQuery: (String) -> Unit,
    onDiscoverOrCreateTool: (String, String, BusinessDepartment) -> Unit,
    onAdvanceToolLifecycle: (String, Boolean) -> Unit,
    onExecuteTool: (String, String) -> Unit,
    onCreateFiling: (String, String, String, String, String, Double, Boolean) -> Unit,
    onApproveFiling: (String) -> Unit,
    onRecordFilingSubmission: (String, String) -> Unit,
    onConfirmAgencyReceipt: (String, String) -> Unit,
    onCreateContract: (String, String, String, Double, String) -> Unit,
    onAdvanceContract: (String, Boolean) -> Unit,
    onPostJournalEntry: (String, String, String, Double, String, String) -> Unit,
    onUpdatePaymentEntry: (String, Boolean, Boolean) -> Unit,
    onRecordQuarterlyTaxEstimate: (Double) -> Unit,
    onCreateCommercialSale: (String, String, Double) -> Unit,
    onRunThreeWayMatch: (String, Double, Double, Double) -> Unit,
    onOnboardWorkforce: (String, String, Boolean) -> Unit,
    onCreateIntellgusOrder: (String, String, String, Double) -> Unit,
    onAuthorizeIntellgusOrder: (String) -> Unit,
    onStartWorkflow: (String, String) -> Unit,
    onAdvanceWorkflow: (String, Boolean, Boolean) -> Unit,
    onRecoverWorkflow: (String) -> Unit,
    onGenerateAiBrief: (String) -> Unit,
    onDismissMessages: () -> Unit,
    onEvaluateRbac: (String, BusinessDepartment, BusinessRecordType, RbacAction) -> Unit = { _, _, _, _ -> },
    onAssignRbacPrincipal: (String, RbacRoleCategory, String, Double) -> Unit = { _, _, _, _ -> },
    onCertifyAccessReview: (String) -> Unit = {},
    onRequestHighRiskGate: (HighRiskGateType, String, BusinessDepartment, String, String, Double, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onAuthorizeHighRiskGate: (String, String, String) -> Unit = { _, _, _ -> },
    onCreateIncident: (String, IncidentSeverity, String, String) -> Unit = { _, _, _, _ -> },
    onAdvanceIncident: (String) -> Unit = {},
    onValidateBackup: (String) -> Unit = {},
    onVerifyRecovery: (String) -> Unit = {},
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
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("muse_business_ops_screen"),
    ) {
        val maxContentWidth = if (maxWidth >= 840.dp) 1020.dp else maxWidth

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxContentWidth),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.BusinessCenter,
                                contentDescription = "Meta Muse Enterprise Business Suite",
                                tint = brand.cyan,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "META MUSE · ENTERPRISE BUSINESS OPS v4.0",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "ANIKA INC · ${state.kpis.totalToolsCount} Unified Tools (Sections 30–49)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = brand.emerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Balanced Books",
                                    tint = brand.emerald,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (state.financials.isDoubleEntryBalanced) "GL BALANCED" else "GL CHECK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.emerald,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BusinessHubSection.entries.forEach { section ->
                            FilterChip(
                                selected = state.activeSection == section,
                                onClick = { onSelectSection(section) },
                                label = { Text(section.label, maxLines = 1) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("biz_hub_tab_${section.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            if (state.isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = maxContentWidth),
                )
            }

            state.errorMessage?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = maxContentWidth)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("biz_error_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissMessages,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss error",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }

            state.bannerMessage?.let { msg ->
                Surface(
                    color = brand.emerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = maxContentWidth)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("biz_status_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissMessages,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss status",
                            )
                        }
                    }
                }
            }

            val listState = remember(state.activeSection) { LazyListState() }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .widthIn(max = maxContentWidth)
                    .testTag("biz_hub_lazy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (state.activeSection) {
                    BusinessHubSection.OVERVIEW_BI -> {
                        bizOverviewBiSection(
                            state = state,
                            onGenerateAiBrief = onGenerateAiBrief,
                            onSelectSection = onSelectSection,
                            onStartWorkflow = onStartWorkflow,
                        )
                    }
                    BusinessHubSection.TOOL_CENTER -> {
                        bizToolCenterSection(
                            state = state,
                            onSelectDepartmentFilter = onSelectDepartmentFilter,
                            onSelectLifecycleFilter = onSelectLifecycleFilter,
                            onUpdateSearchQuery = onUpdateSearchQuery,
                            onDiscoverOrCreateTool = onDiscoverOrCreateTool,
                            onAdvanceToolLifecycle = onAdvanceToolLifecycle,
                            onExecuteTool = onExecuteTool,
                        )
                    }
                    BusinessHubSection.FORMATION_LEGAL_GOV -> {
                        bizFormationLegalGovSection(
                            state = state,
                            onCreateFiling = onCreateFiling,
                            onApproveFiling = onApproveFiling,
                            onRecordFilingSubmission = onRecordFilingSubmission,
                            onConfirmAgencyReceipt = onConfirmAgencyReceipt,
                            onCreateContract = onCreateContract,
                            onAdvanceContract = onAdvanceContract,
                            onchainDeployments = onchainDeployments,
                            linkedWalletAddress = linkedWalletAddress,
                            ethUsdPrice = ethUsdPrice,
                            onDispatchUccLiveTx = onDispatchUccLiveTx,
                            onToggleUccMaturityMonitor = onToggleUccMaturityMonitor,
                            onScanUccMaturitiesNow = onScanUccMaturitiesNow,
                            onUccCalendarSynced = onUccCalendarSynced,
                            onOpenUccConnect = onOpenUccConnect,
                            onOpenConstitutionalAuditLog = onOpenConstitutionalAuditLog,
                        )
                    }
                    BusinessHubSection.FINANCE_BANK_TAX -> {
                        bizFinanceBankTaxSection(
                            state = state,
                            onPostJournalEntry = onPostJournalEntry,
                            onUpdatePaymentEntry = onUpdatePaymentEntry,
                            onRecordQuarterlyTaxEstimate = onRecordQuarterlyTaxEstimate,
                        )
                    }
                    BusinessHubSection.SALES_PROCUREMENT_HR -> {
                        bizSalesProcurementHrSection(
                            state = state,
                            onCreateCommercialSale = onCreateCommercialSale,
                            onRunThreeWayMatch = onRunThreeWayMatch,
                            onOnboardWorkforce = onOnboardWorkforce,
                        )
                    }
                    BusinessHubSection.DEV_COMMS_SEC_INTELLGUS -> {
                        bizDevCommsSecIntellgusSection(
                            state = state,
                            onExecuteTool = onExecuteTool,
                            onCreateIntellgusOrder = onCreateIntellgusOrder,
                            onAuthorizeIntellgusOrder = onAuthorizeIntellgusOrder,
                        )
                    }
                    BusinessHubSection.SECURITY_GOVERNANCE -> {
                        bizSecurityGovernanceSection(
                            state = state,
                            onEvaluateRbac = onEvaluateRbac,
                            onAssignRbacPrincipal = onAssignRbacPrincipal,
                            onCertifyAccessReview = onCertifyAccessReview,
                            onRequestHighRiskGate = onRequestHighRiskGate,
                            onAuthorizeHighRiskGate = onAuthorizeHighRiskGate,
                            onCreateIncident = onCreateIncident,
                            onAdvanceIncident = onAdvanceIncident,
                            onValidateBackup = onValidateBackup,
                            onVerifyRecovery = onVerifyRecovery,
                        )
                    }
                    BusinessHubSection.WORKFLOWS_DATA -> {
                        bizWorkflowsAndSharedDataSection(
                            state = state,
                            onStartWorkflow = onStartWorkflow,
                            onAdvanceWorkflow = onAdvanceWorkflow,
                            onRecoverWorkflow = onRecoverWorkflow,
                        )
                    }
                }
            }
        }
    }
}
