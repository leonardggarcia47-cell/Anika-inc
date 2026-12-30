package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AgentPaymentRecordEntity
import com.example.data.model.AgentTaskDelegationEntity
import com.example.data.model.NexusAuditLedgerEntity
import com.example.data.model.UccOperationType
import com.example.data.model.UniversalConnectionEntity
import com.example.nexus.UniversalConnectTab
import com.example.nexus.UniversalConnectUiState
import com.example.ui.components.UniversalAgentRegistryCard
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Date
import java.util.Locale

@Composable
fun UniversalConnectScreen(
    state: UniversalConnectUiState,
    onSelectTab: (UniversalConnectTab) -> Unit,
    onRegisterAgent: (name: String, platform: String, protocol: String, capabilities: String, division: String, budget: Double, approval: Boolean) -> Unit,
    onDelegateTask: (source: String, target: String, title: String, payload: String) -> Unit,
    onAuthorizePayment: (agentId: String, service: String, amountUsd: Double, protocol: String) -> Unit,
    onDismissMessages: () -> Unit,
    onOpenNexusDashboard: () -> Unit,
    modifier: Modifier = Modifier,
    onRegisterBuilderCode: (agentId: String) -> Unit = {},
    onTestUccProviderConnection: (String) -> Unit = {},
    onToggleUccProviderEnvironment: (String, Boolean) -> Unit = { _, _ -> },
    onPrepareAndValidateUccFiling: (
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onAuthorizeUccFilingFounder: (String) -> Unit = {},
    onSubmitAuthorizedUccFiling: (String) -> Unit = {},
    onReconcileUccFilingStatus: (String) -> Unit = {},
    onExecuteUccProviderQuery: (String, UccOperationType, String, String) -> Unit = { _, _, _, _ -> },
    onOpenConstitutionalAuditLog: () -> Unit = {},
) {
    val brandColors = LocalAnikaBrandColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.lastBannerMessage, state.lastErrorMessage) {
        state.lastBannerMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            onDismissMessages()
        }
        state.lastErrorMessage?.let {
            snackbarHostState.showSnackbar("Error: $it", duration = SnackbarDuration.Long)
            onDismissMessages()
        }
    }

    var agentNameInput by remember { mutableStateOf("") }
    var agentPlatformInput by remember { mutableStateOf("OPENAI") }
    var agentProtocolInput by remember { mutableStateOf("MCP") }
    var agentCapsInput by remember { mutableStateOf("") }
    var agentDivisionInput by remember { mutableStateOf("ENGINEERING") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Hub,
                            contentDescription = null,
                            tint = brandColors.violet,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ANIKA Nexus Universal Connect v1.0",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = "Universal Agent Interoperability, MCP, A2A & Coinbase Agent Payments",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = onOpenNexusDashboard, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Dashboard")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Navigation Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UniversalConnectTab.values().forEach { tab ->
                    val isSelected = tab == state.activeTab
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectTab(tab) },
                        label = { Text(tab.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brandColors.violet,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).testTag("universal_connect_lazy_list"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                when (state.activeTab) {
                    UniversalConnectTab.REGISTRY -> {
                        item {
                            ElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Register New AI Agent",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = brandColors.violet,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = agentNameInput,
                                        onValueChange = { agentNameInput = it },
                                        label = { Text("Agent Name") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = agentCapsInput,
                                        onValueChange = { agentCapsInput = it },
                                        label = { Text("Capabilities (e.g. Financial analysis, Solidity code)") },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            if (agentNameInput.isNotBlank()) {
                                                onRegisterAgent(agentNameInput, agentPlatformInput, agentProtocolInput, agentCapsInput, agentDivisionInput, 1000.0, true)
                                                agentNameInput = ""
                                                agentCapsInput = ""
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = brandColors.violet),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Icon(Icons.Filled.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Register to Universal Registry")
                                    }
                                }
                            }
                        }
                        item {
                            Text(
                                text = "Registered Internal & External AI Agents (${state.agents.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        items(state.agents) { agent ->
                            UniversalAgentRegistryCard(
                                agent = agent,
                                onRegisterBuilderCode = onRegisterBuilderCode,
                            )
                        }
                    }
                    UniversalConnectTab.CONNECTIONS -> {
                        item {
                            Text(
                                text = "MCP Servers & Protocol Connectors (${state.connections.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        items(state.connections) { conn ->
                            ConnectionCard(conn)
                        }
                    }
                    UniversalConnectTab.UCC_CONNECT -> {
                        uccConnectSection(
                            providers = state.uccProviders,
                            filings = state.uccFilings,
                            operationLogs = state.uccOperationLogs,
                            universalAssets = state.universalAssets,
                            lastQuerySummary = state.lastUccQuerySummary,
                            onTestProviderConnection = onTestUccProviderConnection,
                            onToggleProviderEnv = onToggleUccProviderEnvironment,
                            onPrepareAndValidateFiling = onPrepareAndValidateUccFiling,
                            onAuthorizeFilingFounder = onAuthorizeUccFilingFounder,
                            onSubmitAuthorizedFiling = onSubmitAuthorizedUccFiling,
                            onReconcileFiling = onReconcileUccFilingStatus,
                            onExecuteQuery = onExecuteUccProviderQuery,
                            onOpenConstitutionalAuditLog = onOpenConstitutionalAuditLog,
                        )
                    }
                    UniversalConnectTab.DELEGATION -> {
                        item {
                            Text(
                                text = "A2A Agent Task Delegations (${state.taskDelegations.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        items(state.taskDelegations) { task ->
                            DelegationCard(task)
                        }
                    }
                    UniversalConnectTab.PAYMENTS -> {
                        item {
                            Text(
                                text = "Coinbase Wallet MCP & x402 Payments (${state.paymentRecords.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        items(state.paymentRecords) { pay ->
                            PaymentRecordCard(pay)
                        }
                    }
                    UniversalConnectTab.AUDIT -> {
                        item {
                            Text(
                                text = "Immutable Nexus Agent Audit Ledger (${state.auditLedger.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        items(state.auditLedger) { audit ->
                            AuditRecordCard(audit)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionCard(connection: UniversalConnectionEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = connection.providerName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFE8F5E9)) {
                    Text(
                        text = connection.authStatus,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF2E7D32),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Endpoint: ${connection.endpointUrl}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Scopes: ${connection.scopes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun DelegationCard(delegation: AgentTaskDelegationEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = delegation.taskTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFFFF8E1)) {
                    Text(
                        text = delegation.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFF57F17),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = delegation.resultSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Cost: $${delegation.usdcCost} USDC • From ${delegation.sourceAgentId} to ${delegation.targetAgentId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun PaymentRecordCard(payment: AgentPaymentRecordEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "Service: ${payment.recipientService}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFE3F2FD)) {
                    Text(
                        text = "$${payment.amountUsd} ${payment.assetSymbol}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF1565C0),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Protocol: ${payment.paymentProtocol} • Status: ${payment.status}", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "TxHash: ${payment.txHash}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AuditRecordCard(audit: NexusAuditLedgerEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = "[${audit.actionCategory}] Agent: ${audit.agentId}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                Text(text = Date(audit.epochMs).toString().take(19), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = audit.summary, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
            Text(text = audit.verificationEvidence, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
