package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nexus.IpValuationTab
import com.example.nexus.IpValuationUiState
import java.util.Locale

@Composable
fun IpValuationScreen(
    state: IpValuationUiState,
    onSelectTab: (IpValuationTab) -> Unit,
    onSelectAsset: (String) -> Unit,
    onRegisterAsset: (String, String, String, String, Double, Double) -> Unit,
    onUpdateOwnerValue: (String, Double, Double) -> Unit,
    onRunAiAppraisal: (String) -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier,
    onAddComparableTransaction: (
        assetId: String,
        title: String,
        category: String,
        transactionType: String,
        priceUsd: Double,
        sourceName: String,
        transactionDate: String,
        adjustments: String,
        limitations: String,
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onGenerateReport: (assetId: String) -> Unit = {},
    onOpenComparisonMatrix: () -> Unit = {},
) {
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QueryStats,
                            contentDescription = "IP Valuation",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ANIKA IP VALUATION & APPRAISAL ENGINE (NEXUS 7.0)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Income, Market Comparables, Cost & Strategic Models, AI Appraiser & Owner Control",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(onClick = onOpenComparisonMatrix) {
                        Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Owner vs Comps")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IpValuationTab.values().forEach { tab ->
                        FilterChip(
                            selected = state.activeTab == tab,
                            onClick = { onSelectTab(tab) },
                            label = { Text(tab.title) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
        ) {
            when (state.activeTab) {
                IpValuationTab.PORTFOLIO -> PortfolioTab(state, onRegisterAsset, onSelectAsset)
                IpValuationTab.METHODS -> MethodsAndComparablesTab(state, onAddComparableTransaction)
                IpValuationTab.AI_APPRAISER -> AiAppraiserTab(state, onRunAiAppraisal, onGenerateReport)
                IpValuationTab.OWNER_CONTROL -> OwnerControlTab(state, onUpdateOwnerValue)
                IpValuationTab.WORKBENCH -> WorkbenchTab(state)
            }
        }
    }
}

@Composable
private fun PortfolioTab(
    state: IpValuationUiState,
    onRegisterAsset: (String, String, String, String, Double, Double) -> Unit,
    onSelectAsset: (String) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf("Anika Inc") }
    var category by remember { mutableStateOf("MUSIC") }
    var regId by remember { mutableStateOf("US-COPYRIGHT-2026-") }
    var ownerValueStr by remember { mutableStateOf("1000000") }
    var askingStr by remember { mutableStateOf("1250000") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Registered IP Assets (${state.ipAssets.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Button(onClick = { showDialog = !showDialog }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Register IP Asset")
                }
            }
        }

        if (showDialog) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "IP Asset Intake & Registration",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Asset Name") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = owner,
                            onValueChange = { owner = it },
                            label = { Text("Owner / Controller") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            label = { Text("Category (MUSIC, PATENT, FILM, SOFTWARE)") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = regId,
                            onValueChange = { regId = it },
                            label = { Text("Copyright / Trademark / Patent ID") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = ownerValueStr,
                            onValueChange = { ownerValueStr = it },
                            label = { Text("Owner-Assigned Value (USD)") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = askingStr,
                            onValueChange = { askingStr = it },
                            label = { Text("Asking Price (USD)") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val valUsd = ownerValueStr.toDoubleOrNull() ?: 500000.0
                                val askUsd = askingStr.toDoubleOrNull() ?: 600000.0
                                if (name.isNotBlank()) {
                                    onRegisterAsset(name, owner, category, regId, valUsd, askUsd)
                                    name = ""
                                    showDialog = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Save IP Asset Record")
                        }
                    }
                }
            }
        }

        items(state.ipAssets) { asset ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (state.selectedAssetId == asset.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = asset.assetName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFE8F5E9),
                        ) {
                            Text(
                                text = asset.valuationStatus,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF2E7D32),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Category: ${asset.ipCategory} | Owner: ${asset.ownerName} | ID: ${asset.registrationId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Owner-Assigned Value: $${String.format(Locale.US, "%,.2f", asset.ownerAssignedValueUsd)} | Asking: $${String.format(Locale.US, "%,.2f", asset.askingPriceUsd)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = "Income-Based Estimate: $${String.format(Locale.US, "%,.2f", asset.incomeBasedEstimateUsd)} | Market Comparable: $${String.format(Locale.US, "%,.2f", asset.marketComparableEstimateUsd)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = "AI Indicative Estimate: $${String.format(Locale.US, "%,.2f", asset.aiIndicativeValueUsd)} | Collateral LTV: $${String.format(Locale.US, "%,.2f", asset.collateralLtvValuationUsd)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onSelectAsset(asset.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (state.selectedAssetId == asset.id) "Selected Active Asset" else "Select for Appraisal & Comparables")
                    }
                }
            }
        }
    }
}

@Composable
private fun MethodsAndComparablesTab(
    state: IpValuationUiState,
    onAddComparableTransaction: (String, String, String, String, Double, String, String, String, String) -> Unit,
) {
    val activeAssetId = state.selectedAssetId ?: state.ipAssets.firstOrNull()?.id ?: ""
    var showCompForm by remember { mutableStateOf(false) }
    var compTitle by remember { mutableStateOf("") }
    var compPriceStr by remember { mutableStateOf("1100000") }
    var compSource by remember { mutableStateOf("Owner Provided Benchmark") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Valuation Methods & Market Comparables",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Income Approach, Market-Comparable Transactions, Cost & Strategic Models.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = { showCompForm = !showCompForm }) {
                    Text("+ Comparable")
                }
            }
        }

        if (showCompForm && activeAssetId.isNotBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Add Market-Comparable Transaction Record", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = compTitle,
                            onValueChange = { compTitle = it },
                            label = { Text("Comparable Transaction Title") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = compPriceStr,
                            onValueChange = { compPriceStr = it },
                            label = { Text("Transaction Price (USD)") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = compSource,
                            onValueChange = { compSource = it },
                            label = { Text("Source / Citation") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (compTitle.isNotBlank()) {
                                    onAddComparableTransaction(
                                        activeAssetId,
                                        compTitle,
                                        "MUSIC",
                                        "CATALOG_SALE",
                                        compPriceStr.toDoubleOrNull() ?: 1000000.0,
                                        compSource,
                                        "2026-12-01",
                                        "Size and genre parity adjustment",
                                        "Requires independent verification",
                                    )
                                    compTitle = ""
                                    showCompForm = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Save Comparable Transaction")
                        }
                    }
                }
            }
        }

        items(state.valuationMethods) { method ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "${method.methodType} Approach — $${String.format(Locale.US, "%,.2f", method.valuationAmountUsd)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text("Confidence: ${(method.confidenceScore * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(method.methodologySummary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            Text(
                text = "Market-Comparable Transaction Records (${state.comparableTransactions.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
        }

        items(state.comparableTransactions) { comp ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = comp.comparableAssetTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "${comp.transactionType} • $${String.format(Locale.US, "%,.2f", comp.transactionPriceUsd)} ${comp.currency} • ${comp.transactionDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text("Source: ${comp.sourceName}", style = MaterialTheme.typography.bodySmall)
                    Text("Adjustments: ${comp.adjustmentsApplied}", style = MaterialTheme.typography.bodySmall)
                    Text("Limitations: ${comp.comparabilityLimitations}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AiAppraiserTab(
    state: IpValuationUiState,
    onRunAiAppraisal: (String) -> Unit,
    onGenerateReport: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "AI Appraiser & Report Generator",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "AI indicative estimates are analytical models only and never replace owner prices or certified independent appraisals.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        items(state.ipAssets) { asset ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = asset.assetName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "AI Indicative Estimate: $${String.format(Locale.US, "%,.2f", asset.aiIndicativeValueUsd)}",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Income Est: $${String.format(Locale.US, "%,.2f", asset.incomeBasedEstimateUsd)} | Market Est: $${String.format(Locale.US, "%,.2f", asset.marketComparableEstimateUsd)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onRunAiAppraisal(asset.id) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Run AI Scenario")
                        }
                        OutlinedButton(
                            onClick = { onGenerateReport(asset.id) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Export JSON Report")
                        }
                    }
                }
            }
        }

        if (state.valuationReports.isNotEmpty()) {
            item {
                Text(
                    text = "Generated Valuation Reports (${state.valuationReports.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
            items(state.valuationReports) { report ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "${report.assetName} (${report.id})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("Purpose: ${report.valuationPurpose}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Owner: $${String.format(Locale.US, "%,.2f", report.ownerAssignedValueUsd)} | Asking: $${String.format(Locale.US, "%,.2f", report.askingPriceUsd)} | AI Est: $${String.format(Locale.US, "%,.2f", report.aiIndicativeValueUsd)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerControlTab(
    state: IpValuationUiState,
    onUpdateOwnerValue: (String, Double, Double) -> Unit,
) {
    var editValue by remember { mutableStateOf("1250000") }
    var editAsking by remember { mutableStateOf("1500000") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "Owner Value Control Panel",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "The IP owner retains absolute authority over asking price and owner-assigned value. AI estimates never automatically replace owner prices.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        items(state.ipAssets) { asset ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = asset.assetName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editValue,
                        onValueChange = { editValue = it },
                        label = { Text("Owner-Assigned Value (USD)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editAsking,
                        onValueChange = { editAsking = it },
                        label = { Text("Asking Price (USD)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val v = editValue.toDoubleOrNull() ?: asset.ownerAssignedValueUsd
                            val a = editAsking.toDoubleOrNull() ?: asset.askingPriceUsd
                            onUpdateOwnerValue(asset.id, v, a)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Update Owner Asking Price & Value")
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkbenchTab(state: IpValuationUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = "Value Creation Workbench & Professional Network",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "Licensing strategies, royalty optimization, and optional appraiser engagements (credential-gated).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        items(state.valueCreationPlans) { plan ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = plan.strategyTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text("Target: ${plan.targetMetric}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "Projected Impact: +$${String.format(Locale.US, "%,.2f", plan.projectedValueIncreaseUsd)} (${plan.status})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        items(state.appraiserEngagements) { eng ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = eng.appraiserName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "Specialization: ${eng.specialization} | Status: ${eng.engagementStatus} | Credentials Verified: ${eng.verifiedCredentials}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Deliverables: ${eng.deliverables}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
