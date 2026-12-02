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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.MarketPrediction
import java.util.Locale

private val QuickPredictionPairs = listOf("ETH-USD", "BTC-USD", "SOL-USD", "cbETH-USD")

@Composable
fun AdvancedPredictiveAiScreen(
    prediction: MarketPrediction?,
    isPredicting: Boolean,
    errorMessage: String?,
    onRunPrediction: (pair: String, spot: Double?, context: String) -> Unit,
    onExecuteStrategy: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var selectedPair by rememberSaveable { mutableStateOf("ETH-USD") }
    var spotPriceInput by rememberSaveable { mutableStateOf("") }
    var newsContextInput by rememberSaveable {
        mutableStateOf(
            "Base L2 daily active addresses climbing, Uniswap v3 DEX liquidity expanding, and institutional accumulation across ETH/cbETH pools."
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("predictive_ai_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.6f)),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ADVANCED PREDICTIVE AI TRADING AGENT",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Gemini 3.8 Flash Quant Alpha",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Badge(containerColor = brand.emeraldContainer) {
                            Text(
                                text = "LIVE OHLCV",
                                color = brand.emerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickPredictionPairs.forEach { pair ->
                            val isSelected = selectedPair.equals(pair, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedPair = pair },
                                label = {
                                    Text(
                                        text = pair,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = brand.cyanContainer,
                                    selectedLabelColor = brand.cyan,
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = selectedPair,
                        onValueChange = { selectedPair = it },
                        label = { Text("Trading Pair (e.g. ETH-USD, BTC-USD)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("predictive_pair_input"),
                    )
                    OutlinedTextField(
                        value = spotPriceInput,
                        onValueChange = { spotPriceInput = it },
                        label = { Text("Spot Price Override (blank = Live Coinbase Feed)") },
                        placeholder = { Text("Auto-fetch live spot + 24h OHLCV") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("predictive_spot_input"),
                    )
                    OutlinedTextField(
                        value = newsContextInput,
                        onValueChange = { newsContextInput = it },
                        label = { Text("Market & Base L2 Macro Context") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("predictive_context_input"),
                    )

                    Button(
                        onClick = {
                            val parsedSpot = spotPriceInput.trim()
                                .replace("$", "")
                                .replace(",", "")
                                .toDoubleOrNull()
                                ?.takeIf { it > 0.0 }
                            onRunPrediction(selectedPair, parsedSpot, newsContextInput)
                        },
                        enabled = !isPredicting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("run_prediction_btn"),
                    ) {
                        if (isPredicting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Filled.QueryStats, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isPredicting) "Synthesizing Live Market Telemetry…" else "Generate AI Predictive Forecast",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        errorMessage?.let { err ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        if (prediction != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("predictive_result_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ALPHA FORECAST • ${prediction.assetPair}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.emerald,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = prediction.directionalBias.replace("_", " "),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Badge(containerColor = brand.violetContainer) {
                                Text(
                                    text = "${prediction.confidencePercentage}% CONFIDENCE",
                                    color = brand.violet,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Badge(
                                containerColor = if (prediction.liveTelemetryUsed) brand.emeraldContainer else brand.amberContainer,
                            ) {
                                Text(
                                    text = if (prediction.liveTelemetryUsed) "COINBASE LIVE TELEMETRY" else "OPERATOR SNAPSHOT",
                                    color = if (prediction.liveTelemetryUsed) brand.emerald else brand.amber,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Badge(containerColor = brand.cyanContainer) {
                                Text(
                                    text = "HORIZON: ${prediction.timeHorizon.uppercase(Locale.US)}",
                                    color = brand.cyan,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ForecastMetricColumn(
                                label = "Live Spot",
                                value = String.format(Locale.US, "$%,.2f", prediction.currentSpotUsd),
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                alignment = Alignment.Start,
                            )
                            ForecastMetricColumn(
                                label = "Projected Target",
                                value = String.format(Locale.US, "$%,.2f", prediction.predictedTargetUsd),
                                valueColor = brand.emerald,
                                alignment = Alignment.End,
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ForecastMetricColumn(
                                label = "Support",
                                value = String.format(Locale.US, "$%,.2f", prediction.supportUsd),
                                valueColor = brand.cyan,
                                alignment = Alignment.Start,
                            )
                            ForecastMetricColumn(
                                label = "Resistance",
                                value = String.format(Locale.US, "$%,.2f", prediction.resistanceUsd),
                                valueColor = brand.amber,
                                alignment = Alignment.CenterHorizontally,
                            )
                            ForecastMetricColumn(
                                label = "R / R Ratio",
                                value = String.format(Locale.US, "%.2f : 1", prediction.riskRewardRatio),
                                valueColor = brand.emerald,
                                alignment = Alignment.End,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ForecastMetricColumn(
                                label = "Stop-Loss Level",
                                value = String.format(Locale.US, "$%,.2f", prediction.stopLossUsd),
                                valueColor = MaterialTheme.colorScheme.error,
                                alignment = Alignment.Start,
                            )
                            ForecastMetricColumn(
                                label = "Take-Profit Level",
                                value = String.format(Locale.US, "$%,.2f", prediction.takeProfitUsd),
                                valueColor = brand.emerald,
                                alignment = Alignment.End,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = "Quantitative Signals & Order Flow",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.cyan,
                                )
                                Text(
                                    text = "• RSI (14): ${String.format(Locale.US, "%.1f", prediction.rsiIndicator)} • MACD: ${prediction.macdSignal}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "• Base L2 Whale Flow: ${prediction.whaleOrderFlowDelta}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "• Strategy Action: ${prediction.recommendedTradeAction}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.amber,
                                )
                            }
                        }

                        Text(
                            text = "Quantitative Reasoning\n${prediction.aiReasoning}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = brand.emerald,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Policy-Safe AgentWallet Execution Prompt",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = brand.emerald,
                                    )
                                }
                                Text(
                                    text = prediction.suggestedTradePrompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Button(
                                    onClick = { onExecuteStrategy(prediction.suggestedTradePrompt) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = brand.emerald,
                                        contentColor = brand.onEmerald,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("execute_predictive_strategy_btn"),
                                ) {
                                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Stage Trade via AgentWallet", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForecastMetricColumn(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    alignment: Alignment.Horizontal,
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}
