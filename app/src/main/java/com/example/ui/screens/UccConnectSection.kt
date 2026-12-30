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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UccFilingRecordEntity
import com.example.data.model.UccOperationType
import com.example.data.model.UccProviderConnectionStatus
import com.example.data.model.UccProviderOperationLogEntity
import com.example.data.model.UccProviderRecordEntity
import com.example.data.model.UniversalAssetRecordEntity
import com.example.ucc.CscGlobalUccAdapter
import com.example.ucc.CtCorpUccAdapter
import com.example.ucc.GaGscccaWebServiceAdapter
import com.example.ucc.NyDosXml2025Adapter
import com.example.ucc.UccJurisdictionRouter
import com.example.ucc.UccProviderAdapter
import com.example.ucc.WaDolXmlAdapter
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

private val ADAPTER_MAP: Map<String, UccProviderAdapter> = listOf(
    WaDolXmlAdapter(),
    GaGscccaWebServiceAdapter(),
    NyDosXml2025Adapter(),
    CscGlobalUccAdapter(),
    CtCorpUccAdapter(),
).associateBy { it.capabilities.providerId }

fun LazyListScope.uccConnectSection(
    providers: List<UccProviderRecordEntity>,
    filings: List<UccFilingRecordEntity>,
    operationLogs: List<UccProviderOperationLogEntity>,
    universalAssets: List<UniversalAssetRecordEntity>,
    lastQuerySummary: String?,
    onTestProviderConnection: (String) -> Unit,
    onToggleProviderEnv: (String, Boolean) -> Unit,
    onPrepareAndValidateFiling: (
        providerId: String,
        universalAssetId: String,
        debtorName: String,
        debtorEntityType: String,
        debtorJurisdictionCode: String,
        debtorAddress: String,
        securedPartyName: String,
        securedPartyAddress: String,
        collateralDescription: String,
        collateralClass: String,
        securityAgreementRef: String,
        loanAccountId: String,
        obligationAmountUsd: Double,
        filingType: String,
        amendmentType: String,
        originalInitialFilingNumber: String,
    ) -> Unit,
    onAuthorizeFilingFounder: (String) -> Unit,
    onSubmitAuthorizedFiling: (String) -> Unit,
    onReconcileFiling: (String) -> Unit,
    onExecuteQuery: (providerId: String, op: UccOperationType, debtorName: String, filingNumber: String) -> Unit,
    onOpenConstitutionalAuditLog: () -> Unit = {},
) {
    item(key = "ucc_connect_truth_banner") {
        val brand = LocalAnikaBrandColors.current
        Card(
            modifier = Modifier.fillMaxWidth().testTag("ucc_connect_truth_banner"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.6f)),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "META MUSE 6.2 · UCC CONNECT & PROVIDER INTEGRATION",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "System of Record: Universal Asset Registry & Universal Asset Ledger. Registered providers remain CONFIGURATION REQUIRED or UNCONNECTED until AI Studio Secrets credentials pass a live auth & operation test.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    item(key = "ucc_providers_header") {
        Text(
            text = "Government & Commercial UCC Provider Capability Registry (${providers.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }

    items(items = providers, key = { it.providerId }) { prov ->
        UccProviderRegistryCard(
            provider = prov,
            onTestConnection = { onTestProviderConnection(prov.providerId) },
            onToggleEnv = { useSandbox -> onToggleProviderEnv(prov.providerId, useSandbox) },
        )
    }

    item(key = "ucc_transaction_workflow_panel") {
        UccTransactionStagingCard(
            providers = providers,
            universalAssets = universalAssets,
            onPrepareAndValidate = onPrepareAndValidateFiling,
        )
    }

    item(key = "ucc_search_query_panel") {
        UccProviderSearchAndQueryCard(
            providers = providers,
            lastQuerySummary = lastQuerySummary,
            onExecuteQuery = onExecuteQuery,
        )
    }

    item(key = "ucc_doing_business_toolkit") {
        UccBusinessToolkitPanel()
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

    if (filings.isNotEmpty()) {
        item(key = "ucc_tracked_filings_header") {
            Text(
                text = "Tracked UCC Filings, 7-State Verification & Evidence (${filings.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        items(items = filings, key = { it.filingId }) { filing ->
            UccFilingEvidenceCard(
                filing = filing,
                onAuthorizeFounder = { onAuthorizeFilingFounder(filing.filingId) },
                onSubmitAuthorized = { onSubmitAuthorizedFiling(filing.filingId) },
                onReconcile = { onReconcileFiling(filing.filingId) },
            )
        }
    }

    if (operationLogs.isNotEmpty()) {
        item(key = "ucc_operation_logs_header") {
            Text(
                text = "Provider Operation & Evidence Trail (${operationLogs.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        items(items = operationLogs.take(15), key = { it.operationId }) { log ->
            UccOperationLogCard(log)
        }
    }
}

@Composable
private fun UccProviderRegistryCard(
    provider: UccProviderRecordEntity,
    onTestConnection: () -> Unit,
    onToggleEnv: (Boolean) -> Unit,
) {
    val statusEnum = runCatching { UccProviderConnectionStatus.valueOf(provider.connectionStatus) }
        .getOrDefault(UccProviderConnectionStatus.UNCONNECTED)

    val (badgeBg, badgeFg) = when (statusEnum) {
        UccProviderConnectionStatus.OPERATIONAL -> Color(0xFFE8F5E9) to Color(0xFF1B5E20)
        UccProviderConnectionStatus.TESTED,
        UccProviderConnectionStatus.CONNECTED -> Color(0xFFE3F2FD) to Color(0xFF0D47A1)
        UccProviderConnectionStatus.DEGRADED -> Color(0xFFFFF8E1) to Color(0xFFE65100)
        UccProviderConnectionStatus.CONFIGURATION_REQUIRED -> Color(0xFFFFF3E0) to Color(0xFFBF360C)
        UccProviderConnectionStatus.DISCONNECTED,
        UccProviderConnectionStatus.UNCONNECTED -> Color(0xFFFFEBEE) to Color(0xFFB71C1C)
    }

    var expandedDetails by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("ucc_provider_card_${provider.providerId}"),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = provider.officialIdentity,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${provider.providerId} · ${provider.providerClass} · Jurisdictions: ${provider.jurisdictionsCsv}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeBg,
                    modifier = Modifier.testTag("ucc_status_badge_${provider.providerId}"),
                ) {
                    Text(
                        text = statusEnum.displayLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                    )
                }
            }

            Text(
                text = "Protocol: ${provider.protocolFormat}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CapabilityPill("UCC-1", provider.supportsUcc1)
                CapabilityPill("UCC-3", provider.supportsUcc3)
                CapabilityPill("Search/Docs", provider.supportsSearchAndDocRetrieval)
                CapabilityPill("Status/Ack", provider.supportsStatusAndAck)
                CapabilityPill("Secrets Configured", provider.credentialsConfigured)
            }

            Text(
                text = "Last Connection Test (${provider.lastConnectionTestUtc}): ${provider.lastConnectionTestResult}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (expandedDetails) {
                HorizontalDivider()
                Text("Auth & Credentials: ${provider.authAndCredentialRequirements}", style = MaterialTheme.typography.bodySmall)
                Text("Fees & Payment: ${provider.paymentAndFeeRequirements}", style = MaterialTheme.typography.bodySmall)
                Text("Rate Limits & Constraints: ${provider.rateLimitsAndRestrictions}", style = MaterialTheme.typography.bodySmall)
                Text("Sandbox: ${provider.sandboxEndpoint}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                Text("Production: ${provider.productionEndpoint}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                Text("Tested Ops: ${provider.testedOperationsCsv.ifBlank { "None verified" }}", style = MaterialTheme.typography.labelSmall)
                Text("Errors / Retries (${provider.retryCount}): ${provider.errorHistoryJson}", style = MaterialTheme.typography.labelSmall)
                Text("Docs: ${provider.documentationUrlsCsv}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = provider.activeEnvironment == "SANDBOX",
                    onClick = { onToggleEnv(true) },
                    label = { Text("SANDBOX") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
                FilterChip(
                    selected = provider.activeEnvironment == "PRODUCTION",
                    onClick = { onToggleEnv(false) },
                    label = { Text("PROD") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
                OutlinedButton(
                    onClick = { expandedDetails = !expandedDetails },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(if (expandedDetails) "Hide Specs" else "Specs")
                }
                Button(
                    onClick = onTestConnection,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ucc_test_conn_${provider.providerId}"),
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Test")
                }
            }
        }
    }
}

@Composable
private fun CapabilityPill(label: String, supported: Boolean) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (supported) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = if (supported) "✓ $label" else "✕ $label",
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (supported) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun UccTransactionStagingCard(
    providers: List<UccProviderRecordEntity>,
    universalAssets: List<UniversalAssetRecordEntity>,
    onPrepareAndValidate: (
        providerId: String,
        universalAssetId: String,
        debtorName: String,
        debtorEntityType: String,
        debtorJurisdictionCode: String,
        debtorAddress: String,
        securedPartyName: String,
        securedPartyAddress: String,
        collateralDescription: String,
        collateralClass: String,
        securityAgreementRef: String,
        loanAccountId: String,
        obligationAmountUsd: Double,
        filingType: String,
        amendmentType: String,
        originalInitialFilingNumber: String,
    ) -> Unit,
) {
    var selectedProviderId by remember { mutableStateOf(WaDolXmlAdapter.PROVIDER_ID) }
    var selectedAssetId by remember(universalAssets) {
        mutableStateOf(universalAssets.firstOrNull()?.universalAssetId ?: "UAM-VA-ANIKA-CORE")
    }
    var filingType by remember { mutableStateOf("UCC-1") }
    var amendmentType by remember { mutableStateOf("CONTINUATION") }
    var originalFilingNo by remember { mutableStateOf("") }
    var debtorName by remember { mutableStateOf("ANIKA INCORPORATED") }
    var debtorEntityType by remember { mutableStateOf("REGISTERED_ORG") }
    var debtorJurisdiction by remember { mutableStateOf("US-WA") }
    var debtorAddress by remember { mutableStateOf("Bellevue, WA 98004") }
    var securedParty by remember { mutableStateOf("ANIKA CAPITAL / Leonard Garcia (Secured Party)") }
    var collateralDesc by remember { mutableStateOf("All rights, title, IP masters, and contract receivables described in Security Agreement") }
    var securityAgreementRef by remember { mutableStateOf("SEC-AGR-2026-ANIKA-01") }
    var loanAccountId by remember { mutableStateOf("FIN-ACCT-IP-001") }
    var obligationInput by remember { mutableStateOf("25000.00") }

    val selectedAdapter = ADAPTER_MAP[selectedProviderId] ?: WaDolXmlAdapter()
    val routingDecision = remember(debtorEntityType, debtorJurisdiction, selectedProviderId) {
        UccJurisdictionRouter.evaluateRouting(
            debtorEntityType = debtorEntityType,
            debtorJurisdictionCode = debtorJurisdiction,
            collateralClass = "GENERAL_INTANGIBLES_IP",
            selectedProviderId = selectedProviderId,
            providerCapabilities = selectedAdapter.capabilities,
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("ucc_staging_card"),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("10-Step UCC Filing Prep, Jurisdiction Router & Evidence", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            Text("1. Target Provider:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                providers.forEach { p ->
                    FilterChip(
                        selected = selectedProviderId == p.providerId,
                        onClick = { selectedProviderId = p.providerId },
                        label = { Text(p.providerId) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }

            if (universalAssets.isNotEmpty()) {
                Text("2. Link Universal Asset Registry Collateral:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    universalAssets.take(6).forEach { asset ->
                        FilterChip(
                            selected = selectedAssetId == asset.universalAssetId,
                            onClick = {
                                selectedAssetId = asset.universalAssetId
                                collateralDesc = "IP Collateral: ${asset.assetName} (${asset.universalAssetId}, Ref: ${asset.fileOrContractRef})"
                            },
                            label = { Text(asset.assetName.take(24)) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("UCC-1", "UCC-3").forEach { ft ->
                    FilterChip(
                        selected = filingType == ft,
                        onClick = { filingType = ft },
                        label = { Text(ft) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
                listOf("US-WA", "US-GA", "US-NY", "US-DE").forEach { jur ->
                    FilterChip(
                        selected = debtorJurisdiction == jur,
                        onClick = { debtorJurisdiction = jur },
                        label = { Text(jur) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (routingDecision.isCompatibleWithProvider) Color(0xFFE8F5E9) else Color(0xFFFFF8E1),
                modifier = Modifier.fillMaxWidth().testTag("ucc_jurisdiction_routing_box"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "UCC Art. 9 Jurisdiction Routing: Recommended Office = ${routingDecision.recommendedProviderId} (${routingDecision.recommendedFilingJurisdiction})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (routingDecision.isCompatibleWithProvider) Color(0xFF1B5E20) else Color(0xFFE65100),
                    )
                    Text(routingDecision.statutoryBasis, style = MaterialTheme.typography.bodySmall)
                    routingDecision.mismatchWarning?.let { warn ->
                        Text("⚠ $warn", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFFBF360C))
                    }
                }
            }

            OutlinedTextField(value = debtorName, onValueChange = { debtorName = it }, label = { Text("Debtor Legal Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = securedParty, onValueChange = { securedParty = it }, label = { Text("Secured Party") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = collateralDesc, onValueChange = { collateralDesc = it }, label = { Text("Collateral Schedule") }, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = securityAgreementRef, onValueChange = { securityAgreementRef = it }, label = { Text("Security Agreement Ref") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = obligationInput, onValueChange = { obligationInput = it }, label = { Text("Obligation USD") }, modifier = Modifier.weight(1f))
            }
            if (filingType == "UCC-3") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = originalFilingNo, onValueChange = { originalFilingNo = it }, label = { Text("Original Filing #") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = amendmentType, onValueChange = { amendmentType = it }, label = { Text("CONTINUATION / TERMINATION") }, modifier = Modifier.weight(1f))
                }
            }

            Button(
                onClick = {
                    val amt = obligationInput.replace(",", "").toDoubleOrNull() ?: 0.0
                    onPrepareAndValidate(
                        selectedProviderId,
                        selectedAssetId,
                        debtorName,
                        debtorEntityType,
                        debtorJurisdiction,
                        debtorAddress,
                        securedParty,
                        "Bellevue, WA",
                        collateralDesc,
                        "GENERAL_INTANGIBLES_IP",
                        securityAgreementRef,
                        loanAccountId,
                        amt,
                        filingType,
                        amendmentType,
                        originalFilingNo,
                    )
                },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("ucc_prepare_validate_btn"),
            ) {
                Text("Step 1-3: Validate Schema & Stage XML/SOAP Preview")
            }
        }
    }
}

@Composable
private fun UccProviderSearchAndQueryCard(
    providers: List<UccProviderRecordEntity>,
    lastQuerySummary: String?,
    onExecuteQuery: (providerId: String, op: UccOperationType, debtorName: String, filingNumber: String) -> Unit,
) {
    var providerId by remember { mutableStateOf(WaDolXmlAdapter.PROVIDER_ID) }
    var searchDebtor by remember { mutableStateOf("ANIKA INCORPORATED") }
    var searchFilingNo by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("ucc_search_card"),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Provider Index Search, Status & Acknowledgment Retrieval", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                providers.forEach { p ->
                    FilterChip(
                        selected = providerId == p.providerId,
                        onClick = { providerId = p.providerId },
                        label = { Text(p.providerId) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = searchDebtor, onValueChange = { searchDebtor = it }, label = { Text("Debtor Name") }, modifier = Modifier.weight(1f))
                OutlinedTextField(value = searchFilingNo, onValueChange = { searchFilingNo = it }, label = { Text("Filing #") }, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onExecuteQuery(providerId, UccOperationType.SEARCH_DEBTOR, searchDebtor, searchFilingNo) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ucc_search_debtor_btn"),
                ) { Text("Search Debtor") }
                OutlinedButton(
                    onClick = { onExecuteQuery(providerId, UccOperationType.GET_FILING_STATUS, searchDebtor, searchFilingNo) },
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ucc_query_status_btn"),
                ) { Text("Get Status") }
            }
            lastQuerySummary?.let { summary ->
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Text(summary, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun UccFilingEvidenceCard(
    filing: UccFilingRecordEntity,
    onAuthorizeFounder: () -> Unit,
    onSubmitAuthorized: () -> Unit,
    onReconcile: () -> Unit,
) {
    var showPayloads by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("ucc_filing_card_${filing.filingId}"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${filing.filingType} · ${filing.filingId} (${filing.providerId})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(filing.debtorJurisdictionCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text("Asset: ${filing.assetTitle} (${filing.universalAssetId}) · Loan: ${filing.loanOrFinancingAccountId} ($${String.format(Locale.US, "%,.2f", filing.outstandingObligationUsd)})", style = MaterialTheme.typography.bodySmall)
            Text("Debtor: ${filing.debtorName} -> Secured Party: ${filing.securedPartyName}", style = MaterialTheme.typography.bodySmall)
            if (filing.filingNumber.isNotBlank() || filing.receiptReference.isNotBlank()) {
                Text(
                    text = "Filing #: ${filing.filingNumber.ifBlank { "Pending" }} · Tx: ${filing.transactionId.ifBlank { "Pending" }} · Receipt: ${filing.receiptReference.ifBlank { "Pending" }}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1B5E20),
                )
            }
            if (filing.continuationDateIso.isNotBlank()) {
                Text("Lapse/Continuation Date: ${filing.continuationDateIso} | Release Doc: ${filing.releaseDocRef.ifBlank { "Active" }}", style = MaterialTheme.typography.labelSmall)
            }

            // 7 Separate Verification States (explicitly distinct)
            Text("7 Separate Legal & Financial Verification States:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StateTag("1.Ownership", filing.ownershipStatus)
                StateTag("2.Attachment", filing.attachmentStatus)
                StateTag("3.Perfection", filing.perfectionStatus)
                StateTag("4.Priority", filing.priorityStatus)
                StateTag("5.Acceptance", filing.filingAcceptanceStatus)
                StateTag("6.Funding", filing.fundingStatus)
                StateTag("7.Release", filing.releaseStatus)
            }

            if (filing.lastError.isNotBlank()) {
                Text("Error / Block Reason: ${filing.lastError}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFB71C1C))
            }

            OutlinedButton(onClick = { showPayloads = !showPayloads }, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(if (showPayloads) "Hide XML/SOAP Payload & Raw Response" else "Inspect Complete Request & Raw Response")
            }

            if (showPayloads) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Formatted Request Payload:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(filing.rawRequestPayload.take(1500), style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        if (filing.rawProviderResponse.isNotBlank()) {
                            HorizontalDivider()
                            Text("Captured Raw Provider Response:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text(filing.rawProviderResponse.take(1500), style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!filing.founderAuthorized) {
                    Button(
                        onClick = onAuthorizeFounder,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ucc_founder_auth_${filing.filingId}"),
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Step 4: Founder MFA Auth")
                    }
                } else {
                    Button(
                        onClick = onSubmitAuthorized,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ucc_submit_${filing.filingId}"),
                    ) { Text("Step 5: Submit to Provider") }
                    OutlinedButton(
                        onClick = onReconcile,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ucc_reconcile_${filing.filingId}"),
                    ) { Text("Step 9: Reconcile") }
                }
            }
        }
    }
}

@Composable
private fun StateTag(label: String, value: String) {
    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Text(
            text = "$label: $value",
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun UccOperationLogCard(log: UccProviderOperationLogEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${log.providerId} · ${log.operationType}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text("${log.outcome} (HTTP ${log.httpStatusCode})", style = MaterialTheme.typography.labelSmall, color = if (log.outcome == "SUCCESS") Color(0xFF1B5E20) else Color(0xFFB71C1C))
            }
            Text("Env: ${log.environment} · SHA-256: ${log.requestDigestSha256.take(16)}… · ${log.timestampUtc}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
            if (log.errorMessage.isNotBlank()) {
                Text(log.errorMessage, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
