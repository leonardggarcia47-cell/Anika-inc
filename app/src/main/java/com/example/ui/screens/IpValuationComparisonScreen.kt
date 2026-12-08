package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.IpValuationAssetEntity
import com.example.data.model.MarketComparableTransactionEntity
import com.example.nexus.IpValuationUiState
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

@Composable
fun IpValuationComparisonScreen(
    state: IpValuationUiState,
    onSelectAsset: (String) -> Unit,
    onUpdateOwnerValue: (assetId: String, newOwnerValue: Double, newAskingPrice: Double) -> Unit,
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
    ) -> Unit,
    onGenerateReport: (assetId: String) -> Unit,
    onOpenFullWorkbench: () -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var editOwnerAsset by remember { mutableStateOf<IpValuationAssetEntity?>(null) }
    var addComparableAsset by remember { mutableStateOf<IpValuationAssetEntity?>(null) }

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

    val categories = remember(state.ipAssets) {
        listOf("ALL") + state.ipAssets.map { it.ipCategory }.distinct().sorted()
    }
    val filteredAssets = remember(state.ipAssets, selectedCategory) {
        if (selectedCategory == "ALL") state.ipAssets
        else state.ipAssets.filter { it.ipCategory.equals(selectedCategory, ignoreCase = true) }
    }

    val totalOwnerAssigned = remember(filteredAssets) {
        filteredAssets.sumOf { it.ownerAssignedValueUsd }
    }
    val totalMarketComparable = remember(filteredAssets) {
        filteredAssets.sumOf { it.marketComparableEstimateUsd }
    }
    val totalSpreadUsd = totalOwnerAssigned - totalMarketComparable
    val totalSpreadPct = if (totalMarketComparable > 0.0) {
        (totalSpreadUsd / totalMarketComparable) * 100.0
    } else 0.0

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("ip_comparison_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp)
                    .testTag("ip_comparison_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "comparison_header") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                        imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                        contentDescription = "Owner vs Market Comparable IP Comparison",
                                        tint = brand.cyan,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "IP VALUATION COMPARISON MATRIX",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = brand.cyan,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Owner-Assigned vs Market-Comparable Values",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenFullWorkbench,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("ip_comparison_open_workbench_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Full Workbench")
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = brand.amber,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "IP owners retain final authority over owner-assigned values and asking prices. Market-comparable, income, and AI indicative estimates are Room-stored reference benchmarks—never certified independent appraisals.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "portfolio_totals") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ip_comparison_totals_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Portfolio Comparison Summary (${filteredAssets.size} Assets • ${state.comparableTransactions.size} Comparables)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SummaryMetricTile(
                                    label = "Total Owner-Assigned",
                                    value = formatUsdCompact(totalOwnerAssigned),
                                    accent = brand.emerald,
                                    modifier = Modifier.weight(1f),
                                )
                                SummaryMetricTile(
                                    label = "Total Market-Comparable",
                                    value = formatUsdCompact(totalMarketComparable),
                                    accent = brand.cyan,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val sign = if (totalSpreadUsd >= 0.0) "+" else "-"
                                val spreadColor = if (totalSpreadUsd >= 0.0) brand.amber else brand.emerald
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (totalSpreadUsd >= 0.0) "Owner Premium vs Comps" else "Comps Above Owner Value",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "$sign${formatUsd(abs(totalSpreadUsd))} ($sign${String.format(Locale.US, "%.1f", abs(totalSpreadPct))}%)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = spreadColor,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "category_filter_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ip_comparison_filter_$cat"),
                            )
                        }
                    }
                }

                if (filteredAssets.isEmpty()) {
                    item(key = "empty_assets") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, brand.cardBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "No IP valuation records in Room for '$selectedCategory'",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Register an asset in the IP Valuation Workbench or switch category filter to ALL.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(filteredAssets, key = { it.id }) { asset ->
                        val linkedComps = state.comparableTransactions.filter { it.assetId == asset.id }
                        IpAssetComparisonCard(
                            asset = asset,
                            comparables = linkedComps,
                            isSelected = state.selectedAssetId == asset.id,
                            onSelect = { onSelectAsset(asset.id) },
                            onEditOwnerValue = { editOwnerAsset = asset },
                            onAddComparable = { addComparableAsset = asset },
                            onExportReport = { onGenerateReport(asset.id) },
                        )
                    }
                }
            }
        }
    }

    editOwnerAsset?.let { asset ->
        EditOwnerValuationDialog(
            asset = asset,
            onDismiss = { editOwnerAsset = null },
            onSave = { newOwner, newAsking ->
                onUpdateOwnerValue(asset.id, newOwner, newAsking)
                editOwnerAsset = null
            },
        )
    }

    addComparableAsset?.let { asset ->
        AddComparableRecordDialog(
            asset = asset,
            onDismiss = { addComparableAsset = null },
            onSave = { title, txType, priceUsd, source, txDate, adjustments, limitations ->
                onAddComparableTransaction(
                    asset.id,
                    title,
                    asset.ipCategory,
                    txType,
                    priceUsd,
                    source,
                    txDate,
                    adjustments,
                    limitations,
                )
                addComparableAsset = null
            },
        )
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
    }
}

@Composable
private fun IpAssetComparisonCard(
    asset: IpValuationAssetEntity,
    comparables: List<MarketComparableTransactionEntity>,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEditOwnerValue: () -> Unit,
    onAddComparable: () -> Unit,
    onExportReport: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val ownerVal = asset.ownerAssignedValueUsd
    val marketVal = asset.marketComparableEstimateUsd
    val deltaUsd = ownerVal - marketVal
    val deltaPct = if (marketVal > 0.0) (deltaUsd / marketVal) * 100.0 else 0.0
    val maxScale = max(
        max(ownerVal, marketVal),
        max(asset.askingPriceUsd, max(asset.incomeBasedEstimateUsd, asset.strategicValueUsd)),
    ).coerceAtLeast(1.0)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) brand.cyan else brand.cardBorder,
        ),
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ip_comparison_asset_${asset.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.assetName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${asset.ipCategory} • Owner: ${asset.ownerName} • ${asset.registrationId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Badge(containerColor = brand.emeraldContainer) {
                        Text(
                            text = asset.valuationStatus,
                            color = brand.emerald,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    if (asset.isTestData) {
                        Badge(containerColor = brand.amberContainer) {
                            Text(
                                text = "SAMPLE / TEST DATA",
                                color = brand.amber,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            // Dual Bar Comparison Chart: Owner-Assigned vs Market-Comparable
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Owner-Assigned Value",
                            style = MaterialTheme.typography.labelMedium,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = formatUsd(ownerVal),
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = brand.emerald,
                        )
                    }

                    val ownerFraction = (ownerVal / maxScale).toFloat().coerceIn(0.03f, 1f)
                    val marketFraction = (marketVal / maxScale).toFloat().coerceIn(0.03f, 1f)
                    val trackBg = MaterialTheme.colorScheme.surfaceContainerLowest
                    val ownerColor = brand.emerald
                    val marketColor = brand.cyan

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                    ) {
                        val barH = 12.dp.toPx()
                        val gap = 8.dp.toPx()
                        val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        // Owner Bar
                        drawRoundRect(
                            color = trackBg,
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width, barH),
                            cornerRadius = radius,
                        )
                        drawRoundRect(
                            color = ownerColor,
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width * ownerFraction, barH),
                            cornerRadius = radius,
                        )
                        // Market Comparable Bar
                        drawRoundRect(
                            color = trackBg,
                            topLeft = Offset(0f, barH + gap),
                            size = Size(size.width, barH),
                            cornerRadius = radius,
                        )
                        drawRoundRect(
                            color = marketColor,
                            topLeft = Offset(0f, barH + gap),
                            size = Size(size.width * marketFraction, barH),
                            cornerRadius = radius,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Market-Comparable Estimate",
                            style = MaterialTheme.typography.labelMedium,
                            color = brand.cyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = formatUsd(marketVal),
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = brand.cyan,
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    val sign = if (deltaUsd >= 0.0) "+" else "-"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Owner vs Market Spread",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "$sign${formatUsd(abs(deltaUsd))} ($sign${String.format(Locale.US, "%.1f", abs(deltaPct))}%)",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (deltaUsd >= 0.0) brand.amber else brand.emerald,
                        )
                    }
                }
            }

            // Secondary valuation model breakdown
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Valuation Model Breakdown (All Benchmarks Separated)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                MetricLine("Asking Price (Owner Set)", formatUsd(asset.askingPriceUsd))
                MetricLine("Income-Based Estimate (DCF)", formatUsd(asset.incomeBasedEstimateUsd))
                MetricLine("Cost-Based Estimate", formatUsd(asset.costBasedEstimateUsd))
                MetricLine("Strategic Value Benchmark", formatUsd(asset.strategicValueUsd))
                MetricLine("AI Indicative Model (Non-Certified)", formatUsd(asset.aiIndicativeValueUsd))
                MetricLine("Collateral LTV Valuation", formatUsd(asset.collateralLtvValuationUsd))
                MetricLine(
                    "Independent Certified Appraisal",
                    asset.independentAppraisalValueUsd?.let { formatUsd(it) } ?: "Pending Certification",
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Market-Comparable Transaction Records
            Text(
                text = "Linked Market-Comparable Transactions (${comparables.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
            if (comparables.isEmpty()) {
                Text(
                    text = "No comparable transactions recorded yet. Add one below to refine the market-comparable benchmark.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                comparables.forEach { comp ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = comp.comparableAssetTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = formatUsd(comp.transactionPriceUsd),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = FontFamily.Monospace,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = "${comp.transactionType} • ${comp.transactionDate} • Source: ${comp.sourceName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Adjustments: ${comp.adjustmentsApplied}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = "Limitations: ${comp.comparabilityLimitations}",
                                style = MaterialTheme.typography.bodySmall,
                                color = brand.amber,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onEditOwnerValue,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("ip_comparison_edit_owner_${asset.id}"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Owner Value", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onAddComparable,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("ip_comparison_add_comp_${asset.id}"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Comp", maxLines = 1)
                }
                Button(
                    onClick = onExportReport,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("ip_comparison_export_${asset.id}"),
                ) {
                    Icon(Icons.Filled.QueryStats, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("JSON", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MetricLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun EditOwnerValuationDialog(
    asset: IpValuationAssetEntity,
    onDismiss: () -> Unit,
    onSave: (Double, Double) -> Unit,
) {
    var ownerValueText by remember { mutableStateOf(asset.ownerAssignedValueUsd.toLong().toString()) }
    var askingText by remember { mutableStateOf(asset.askingPriceUsd.toLong().toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Update Owner-Assigned Value",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = asset.assetName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = ownerValueText,
                    onValueChange = { ownerValueText = it },
                    label = { Text("Owner-Assigned Value (USD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = askingText,
                    onValueChange = { askingText = it },
                    label = { Text("Asking Price (USD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val ov = ownerValueText.toDoubleOrNull() ?: asset.ownerAssignedValueUsd
                            val ask = askingText.toDoubleOrNull() ?: asset.askingPriceUsd
                            onSave(ov, ask)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Save Owner Price")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddComparableRecordDialog(
    asset: IpValuationAssetEntity,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        txType: String,
        priceUsd: Double,
        source: String,
        txDate: String,
        adjustments: String,
        limitations: String,
    ) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var txType by remember { mutableStateOf("CATALOG_SALE") }
    var priceStr by remember { mutableStateOf("1200000") }
    var source by remember { mutableStateOf("Owner Provided Benchmark") }
    var txDate by remember { mutableStateOf("2026-12-01") }
    var adjustments by remember { mutableStateOf("Catalog size & royalty parity adjustment") }
    var limitations by remember { mutableStateOf("Reference benchmark; requires independent verification") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Add Market-Comparable Transaction",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Linked Asset: ${asset.assetName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Comparable Asset Title") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = txType,
                    onValueChange = { txType = it },
                    label = { Text("Transaction Type (CATALOG_SALE, LICENSE)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = priceStr,
                    onValueChange = { priceStr = it },
                    label = { Text("Transaction Price (USD)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    label = { Text("Source / Citation") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = txDate,
                    onValueChange = { txDate = it },
                    label = { Text("Transaction Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = adjustments,
                    onValueChange = { adjustments = it },
                    label = { Text("Adjustments Applied") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = limitations,
                    onValueChange = { limitations = it },
                    label = { Text("Comparability Limitations") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onSave(
                                    title,
                                    txType,
                                    priceStr.toDoubleOrNull() ?: 1000000.0,
                                    source,
                                    txDate,
                                    adjustments,
                                    limitations,
                                )
                            }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Save Comparable")
                    }
                }
            }
        }
    }
}

private fun formatUsd(amount: Double): String {
    return "$" + String.format(Locale.US, "%,.2f", amount)
}

private fun formatUsdCompact(amount: Double): String {
    return when {
        amount >= 1_000_000.0 -> "$" + String.format(Locale.US, "%.2fM", amount / 1_000_000.0)
        amount >= 1_000.0 -> "$" + String.format(Locale.US, "%.1fK", amount / 1_000.0)
        else -> formatUsd(amount)
    }
}
