package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.finos.FedRatePoint
import com.example.finos.ReserveSnapshotRecord
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private fun formatCompactUsd(amount: Double): String = when {
    amount >= 1_000_000_000.0 -> String.format(Locale.US, "$%.2fB", amount / 1_000_000_000.0)
    amount >= 1_000_000.0 -> String.format(Locale.US, "$%.2fM", amount / 1_000_000.0)
    amount >= 1_000.0 -> String.format(Locale.US, "$%.1fK", amount / 1_000.0)
    else -> String.format(Locale.US, "$%.0f", amount)
}

@Composable
fun HistoricalRatiosChartCard(
    snapshots: List<ReserveSnapshotRecord>,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var showLcr by remember { mutableStateOf(true) }
    var showTier1Rbc by remember { mutableStateOf(true) }
    var showLeverage by remember { mutableStateOf(true) }
    var showReservePct by remember { mutableStateOf(false) }
    var selectedIdx by remember(snapshots.size) { mutableStateOf((snapshots.size - 1).coerceAtLeast(0)) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("fed_ratios_chart_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, tint = brand.cyan, modifier = Modifier.size(20.dp))
                Column {
                    Text("Historical Ratios Dashboard", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text("Native Compose responsive chart · tap chart to inspect snapshot", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = showLcr,
                    onClick = { showLcr = !showLcr },
                    label = { Text("LCR %") },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("chart_toggle_lcr"),
                )
                FilterChip(
                    selected = showTier1Rbc,
                    onClick = { showTier1Rbc = !showTier1Rbc },
                    label = { Text("Tier 1 RBC %") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
                FilterChip(
                    selected = showLeverage,
                    onClick = { showLeverage = !showLeverage },
                    label = { Text("Leverage %") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
                FilterChip(
                    selected = showReservePct,
                    onClick = { showReservePct = !showReservePct },
                    label = { Text("Reserve/Dep %") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
            }

            if (snapshots.isEmpty()) {
                ChartEmptyState("No reserve snapshots recorded yet. Open the Snapshot Ledger tab to save your first real snapshot and plot historical ratios.")
            } else {
                val activeSeries = buildList {
                    if (showLcr) add(Triple("LCR %", brand.cyan, snapshots.map { it.lcrPct }))
                    if (showTier1Rbc) add(Triple("Tier 1 RBC %", brand.emerald, snapshots.map { it.tier1RbcPct }))
                    if (showLeverage) add(Triple("Leverage %", brand.amber, snapshots.map { it.tier1LeveragePct }))
                    if (showReservePct) add(Triple("Reserve/Dep %", MaterialTheme.colorScheme.secondary, snapshots.map { it.reserveToDepositPct }))
                }
                val safeValues = activeSeries.flatMap { it.third }.ifEmpty { listOf(100.0) }
                val rawMax = max(safeValues.maxOrNull() ?: 100.0, if (showLcr) 110.0 else 15.0)
                val maxY = (rawMax * 1.12).coerceAtLeast(10.0)
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                val refLineColor = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(String.format(Locale.US, "Max %.1f%%", maxY), style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (showLcr) {
                        Text("Dashed line = 100% Basel III LCR floor", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .pointerInput(snapshots.size) {
                            detectTapGestures { offset ->
                                if (snapshots.size <= 1) {
                                    selectedIdx = 0
                                } else {
                                    val pad = 16.dp.toPx()
                                    val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                                    val frac = ((offset.x - pad) / usable).coerceIn(0f, 1f)
                                    selectedIdx = (frac * (snapshots.size - 1)).roundToInt().coerceIn(0, snapshots.lastIndex)
                                }
                            }
                        },
                ) {
                    val padX = 16.dp.toPx()
                    val padY = 12.dp.toPx()
                    val w = (size.width - padX * 2f).coerceAtLeast(1f)
                    val h = (size.height - padY * 2f).coerceAtLeast(1f)
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                    // Grid lines
                    for (step in 0..4) {
                        val y = padY + (h * step / 4f)
                        drawLine(gridColor, Offset(padX, y), Offset(padX + w, y), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                    }

                    // 100% Basel III LCR reference threshold
                    if (showLcr && 100.0 <= maxY) {
                        val refY = padY + h * (1f - (100.0 / maxY).toFloat())
                        drawLine(refLineColor, Offset(padX, refY), Offset(padX + w, refY), strokeWidth = 1.5.dp.toPx(), pathEffect = dash)
                    }

                    fun xFor(index: Int): Float = if (snapshots.size == 1) padX + w / 2f else padX + (w * index / (snapshots.size - 1).toFloat())
                    fun yFor(value: Double): Float = padY + h * (1f - (value / maxY).toFloat().coerceIn(0f, 1f))

                    // Selected vertical cursor line
                    val cursorX = xFor(selectedIdx.coerceIn(0, snapshots.lastIndex))
                    drawLine(gridColor.copy(alpha = 0.9f), Offset(cursorX, padY), Offset(cursorX, padY + h), strokeWidth = 1.5.dp.toPx())

                    activeSeries.forEachIndexed { sIdx, (_, color, values) ->
                        val linePath = Path()
                        val areaPath = Path()
                        values.forEachIndexed { i, v ->
                            val x = xFor(i)
                            val y = yFor(v)
                            if (i == 0) {
                                linePath.moveTo(x, y)
                                areaPath.moveTo(x, padY + h)
                                areaPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                areaPath.lineTo(x, y)
                            }
                            if (i == values.lastIndex) {
                                areaPath.lineTo(x, padY + h)
                                areaPath.close()
                            }
                        }
                        if (sIdx == 0 && values.size > 1) {
                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.02f))),
                            )
                        }
                        if (values.size > 1) {
                            drawPath(
                                path = linePath,
                                color = color,
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                        values.forEachIndexed { i, v ->
                            val isSel = i == selectedIdx.coerceIn(0, values.lastIndex)
                            drawCircle(
                                color = color,
                                radius = if (isSel) 5.5.dp.toPx() else 3.5.dp.toPx(),
                                center = Offset(xFor(i), yFor(v)),
                            )
                        }
                    }
                }

                // Tooltip card for inspected snapshot
                val active = snapshots[selectedIdx.coerceIn(0, snapshots.lastIndex)]
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("fed_ratios_tooltip"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${active.snapshotDateIso} · ${active.institutionName} (${active.pcaCategory})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LegendValue("LCR", String.format(Locale.US, "%.1f%%", active.lcrPct), brand.cyan)
                            LegendValue("T1 RBC", String.format(Locale.US, "%.1f%%", active.tier1RbcPct), brand.emerald)
                            LegendValue("Lev", String.format(Locale.US, "%.1f%%", active.tier1LeveragePct), brand.amber)
                            LegendValue("Res/Dep", String.format(Locale.US, "%.1f%%", active.reserveToDepositPct), MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReserveSnapshotsBarChartCard(
    snapshots: List<ReserveSnapshotRecord>,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var selectedIdx by remember(snapshots.size) { mutableStateOf((snapshots.size - 1).coerceAtLeast(0)) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("fed_reserves_bar_chart_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.BarChart, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(20.dp))
                Column {
                    Text("Reserve Snapshots (HQLA · Outflows · Fed Balance)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text("Grouped bar snapshot comparison · tap any group to inspect", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (snapshots.isEmpty()) {
                ChartEmptyState("Save reserve snapshots in the Snapshot Ledger tab to compare HQLA, 30-day stressed outflows, and Federal Reserve balances.")
            } else {
                val maxVal = snapshots.maxOf { maxOf(it.hqlaUsd, it.netOutflows30dUsd, it.fedReserveBalanceUsd) }.coerceAtLeast(1.0)
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendSwatch("HQLA", brand.cyan)
                    LegendSwatch("30d Outflows", brand.amber)
                    LegendSwatch("Fed Balance", brand.emerald)
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .pointerInput(snapshots.size) {
                            detectTapGestures { offset ->
                                val groupW = size.width / snapshots.size.toFloat().coerceAtLeast(1f)
                                selectedIdx = (offset.x / groupW).toInt().coerceIn(0, snapshots.lastIndex)
                            }
                        },
                ) {
                    val padY = 10.dp.toPx()
                    val h = (size.height - padY * 2f).coerceAtLeast(1f)
                    val groupW = size.width / snapshots.size.toFloat()
                    val barW = (groupW * 0.22f).coerceIn(4.dp.toPx(), 24.dp.toPx())
                    val gap = barW * 0.25f

                    for (step in 0..3) {
                        val y = padY + (h * step / 3f)
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }

                    snapshots.forEachIndexed { idx, s ->
                        val cx = idx * groupW + groupW / 2f
                        val isSel = idx == selectedIdx.coerceIn(0, snapshots.lastIndex)
                        if (isSel) {
                            drawRect(
                                color = brand.cyan.copy(alpha = 0.08f),
                                topLeft = Offset(idx * groupW, padY),
                                size = Size(groupW, h),
                            )
                        }
                        val vals = listOf(s.hqlaUsd to brand.cyan, s.netOutflows30dUsd to brand.amber, s.fedReserveBalanceUsd to brand.emerald)
                        val startX = cx - ((barW * 3f) + (gap * 2f)) / 2f
                        vals.forEachIndexed { bIdx, (v, color) ->
                            val bh = (h * (v / maxVal).toFloat()).coerceAtLeast(2.dp.toPx())
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(startX + bIdx * (barW + gap), padY + h - bh),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            )
                        }
                    }
                }

                val active = snapshots[selectedIdx.coerceIn(0, snapshots.lastIndex)]
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("fed_reserves_tooltip"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(active.snapshotDateIso, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        LegendValue("HQLA", formatCompactUsd(active.hqlaUsd), brand.cyan)
                        LegendValue("Outflows", formatCompactUsd(active.netOutflows30dUsd), brand.amber)
                        LegendValue("Fed Bal", formatCompactUsd(active.fedReserveBalanceUsd), brand.emerald)
                    }
                }
            }
        }
    }
}

@Composable
fun NyFedRatesChartCard(
    sofrPoints: List<FedRatePoint>,
    effrPoints: List<FedRatePoint>,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val combinedDates = remember(sofrPoints, effrPoints) {
        (sofrPoints.map { it.effectiveDate } + effrPoints.map { it.effectiveDate }).distinct().sorted()
    }
    var selectedIdx by remember(combinedDates.size) { mutableStateOf((combinedDates.size - 1).coerceAtLeast(0)) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("fed_nyfed_rates_chart_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Live NY Fed Reference Rates (SOFR vs. EFFR)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendSwatch("SOFR (Secured)", brand.cyan)
                LegendSwatch("EFFR (Fed Funds)", brand.amber)
            }
            if (combinedDates.isEmpty()) {
                ChartEmptyState("Tap 'Sync Live NY Fed Rates (SOFR & EFFR)' above to plot real Federal Reserve Bank of New York Markets API time-series data.")
            } else {
                val allRates = (sofrPoints + effrPoints).map { it.percentRate }
                val minRate = (allRates.minOrNull() ?: 0.0) - 0.15
                val maxRate = (allRates.maxOrNull() ?: 5.0) + 0.15
                val span = (maxRate - minRate).coerceAtLeast(0.2)
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                val sofrMap = remember(sofrPoints) { sofrPoints.associateBy { it.effectiveDate } }
                val effrMap = remember(effrPoints) { effrPoints.associateBy { it.effectiveDate } }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .pointerInput(combinedDates.size) {
                            detectTapGestures { offset ->
                                if (combinedDates.size <= 1) {
                                    selectedIdx = 0
                                } else {
                                    val pad = 16.dp.toPx()
                                    val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                                    val frac = ((offset.x - pad) / usable).coerceIn(0f, 1f)
                                    selectedIdx = (frac * (combinedDates.size - 1)).roundToInt().coerceIn(0, combinedDates.lastIndex)
                                }
                            }
                        },
                ) {
                    val padX = 16.dp.toPx()
                    val padY = 12.dp.toPx()
                    val w = (size.width - padX * 2f).coerceAtLeast(1f)
                    val h = (size.height - padY * 2f).coerceAtLeast(1f)

                    for (step in 0..3) {
                        val y = padY + (h * step / 3f)
                        drawLine(gridColor, Offset(padX, y), Offset(padX + w, y), strokeWidth = 1.dp.toPx())
                    }

                    fun xFor(i: Int): Float = if (combinedDates.size == 1) padX + w / 2f else padX + (w * i / (combinedDates.size - 1).toFloat())
                    fun yFor(rate: Double): Float = padY + h * (1f - ((rate - minRate) / span).toFloat().coerceIn(0f, 1f))

                    listOf(sofrMap to brand.cyan, effrMap to brand.amber).forEach { (map, color) ->
                        val path = Path()
                        var started = false
                        combinedDates.forEachIndexed { idx, d ->
                            val pt = map[d] ?: return@forEachIndexed
                            val x = xFor(idx)
                            val y = yFor(pt.percentRate)
                            if (!started) {
                                path.moveTo(x, y)
                                started = true
                            } else {
                                path.lineTo(x, y)
                            }
                            drawCircle(color, radius = if (idx == selectedIdx) 5.dp.toPx() else 3.dp.toPx(), center = Offset(x, y))
                        }
                        if (started && combinedDates.size > 1) {
                            drawPath(path, color = color, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }

                val activeDate = combinedDates[selectedIdx.coerceIn(0, combinedDates.lastIndex)]
                val sPt = sofrMap[activeDate]
                val ePt = effrMap[activeDate]
                val spreadBps = if (sPt != null && ePt != null) ((sPt.percentRate - ePt.percentRate) * 100.0) else null
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("fed_nyfed_tooltip"),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(activeDate, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        LegendValue("SOFR", sPt?.let { String.format(Locale.US, "%.2f%%", it.percentRate) } ?: "—", brand.cyan)
                        LegendValue("EFFR", ePt?.let { String.format(Locale.US, "%.2f%%", it.percentRate) } ?: "—", brand.amber)
                        LegendValue("Spread", spreadBps?.let { String.format(Locale.US, "%+.0f bps", it) } ?: "—", brand.emerald)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartEmptyState(message: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp),
        )
    }
}

@Composable
private fun LegendSwatch(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LegendValue(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.End) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold))
    }
}
