package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.analytics.BaseIpTokenAnalyticsEngine
import com.example.analytics.BaseIpTokenSummary
import com.example.analytics.BaseIpTxRecord
import com.example.analytics.TokenChartTimeframe
import com.example.analytics.TokenDataPoint
import com.example.analytics.TokenMetricType
import com.example.analytics.TxBreakdownMetrics
import com.example.ui.components.AnimatedAssetStatusBadge
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

enum class ChartDisplayMode(val label: String) {
    RECHARTS_WEB("Recharts (Web)"),
    NATIVE_CANVAS("Native Compose"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaseIpTokenAnalyticsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialSummary: BaseIpTokenSummary = BaseIpTokenAnalyticsEngine.defaultTokenSummary(),
    onInspectContract: () -> Unit = {},
) {
    val brand = LocalAnikaBrandColors.current
    var summary by remember { mutableStateOf(initialSummary) }
    var selectedTimeframe by remember { mutableStateOf(TokenChartTimeframe.TWENTY_FOUR_HOURS) }
    var selectedMetric by remember { mutableStateOf(TokenMetricType.PRICE) }
    var chartMode by remember { mutableStateOf(ChartDisplayMode.RECHARTS_WEB) }

    val series = remember(selectedTimeframe, summary.currentPriceUsd) {
        BaseIpTokenAnalyticsEngine.generateTimeSeries(selectedTimeframe, summary.currentPriceUsd)
    }

    val liveTxFeed = remember {
        BaseIpTokenAnalyticsEngine.generateLiveTransactionFeed()
    }

    val breakdownMetrics = remember(liveTxFeed) {
        BaseIpTokenAnalyticsEngine.calculateBreakdown(liveTxFeed)
    }

    val rechartsHtml = remember(summary, series, selectedMetric, selectedTimeframe) {
        BaseIpTokenAnalyticsEngine.generateRechartsHtml(
            summary = summary,
            dataPoints = series,
            metric = selectedMetric,
            timeframe = selectedTimeframe,
        )
    }

    Scaffold(
        modifier = modifier.testTag("base_ip_token_analytics_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Base IP Token Analytics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "\$ANIKA • Base Mainnet (8453)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("token_analytics_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            summary = BaseIpTokenAnalyticsEngine.defaultTokenSummary()
                        },
                        modifier = Modifier.testTag("token_analytics_refresh_button"),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Data")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .testTag("token_analytics_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Metric Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("token_analytics_hero_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ),
                    shape = RoundedCornerShape(16.dp),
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
                            Column {
                                Text(
                                    text = summary.tokenName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "\$${String.format(Locale.US, "%.2f", summary.currentPriceUsd)}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            AnimatedAssetStatusBadge(
                                label = "+${String.format(Locale.US, "%.2f", summary.priceChange24hPercent)}% (24H)",
                                accentColor = brand.emerald,
                                containerColor = brand.emeraldContainer,
                                modifier = Modifier.testTag("token_analytics_gain_badge"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatBoxItem(
                                label = "Market Cap",
                                value = "\$${String.format(Locale.US, "%,.1f", summary.marketCapUsd / 1_000_000.0)}M",
                                modifier = Modifier.weight(1f),
                            )
                            StatBoxItem(
                                label = "24h Volume",
                                value = "\$${String.format(Locale.US, "%,.1f", summary.volume24hUsd / 1_000_000.0)}M",
                                modifier = Modifier.weight(1f),
                            )
                            StatBoxItem(
                                label = "Liquidity Pool",
                                value = "\$${String.format(Locale.US, "%,.1f", summary.liquidityPoolUsd / 1_000_000.0)}M",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Controls: Timeframe, Metric, and Display Engine
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Timeframe Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TokenChartTimeframe.entries.forEach { tf ->
                            FilterChip(
                                selected = selectedTimeframe == tf,
                                onClick = { selectedTimeframe = tf },
                                label = { Text(tf.label) },
                                modifier = Modifier.testTag("timeframe_chip_${tf.label}"),
                            )
                        }
                    }

                    // Metric and Mode Switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TokenMetricType.entries.forEach { m ->
                                FilterChip(
                                    selected = selectedMetric == m,
                                    onClick = { selectedMetric = m },
                                    label = { Text(m.label) },
                                    modifier = Modifier.testTag("metric_chip_${m.name}"),
                                )
                            }
                        }

                        // Mode toggle button
                        FilledTonalButton(
                            onClick = {
                                chartMode = if (chartMode == ChartDisplayMode.RECHARTS_WEB) {
                                    ChartDisplayMode.NATIVE_CANVAS
                                } else {
                                    ChartDisplayMode.RECHARTS_WEB
                                }
                            },
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .testTag("chart_mode_toggle"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                if (chartMode == ChartDisplayMode.RECHARTS_WEB) Icons.Default.Web else Icons.Default.ShowChart,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(chartMode.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Live Chart Viewer (Recharts WebView or Native Canvas)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .testTag("token_analytics_chart_container"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    border = CardDefaults.outlinedCardBorder(),
                ) {
                    if (chartMode == ChartDisplayMode.RECHARTS_WEB) {
                        RechartsWebView(
                            html = rechartsHtml,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        NativeComposeTokenChart(
                            series = series,
                            metric = selectedMetric,
                            accentColor = brand.cyan,
                            gradientBottom = brand.cyanContainer,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                        )
                    }
                }
            }

            // Transaction Breakdown Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("token_analytics_breakdown_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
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
                            Text(
                                text = "Transaction Flow Breakdown",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            val buyPressurePct = (breakdownMetrics.buyPressureRatio * 100).toInt()
                            AnimatedAssetStatusBadge(
                                label = "$buyPressurePct% Buy Pressure",
                                accentColor = brand.emerald,
                                containerColor = brand.emeraldContainer,
                            )
                        }

                        // Buy vs Sell visual bar
                        LinearProgressIndicator(
                            progress = { breakdownMetrics.buyPressureRatio.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = brand.emerald,
                            trackColor = MaterialTheme.colorScheme.error,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Buys: ${breakdownMetrics.buyCount} (\$${String.format(Locale.US, "%,.0f", breakdownMetrics.buyVolumeUsd)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = brand.emerald,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Sells: ${breakdownMetrics.sellCount} (\$${String.format(Locale.US, "%,.0f", breakdownMetrics.sellVolumeUsd)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // Live On-Chain Transaction Feed Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Live On-Chain Transaction Feed",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    AnimatedAssetStatusBadge(
                        label = "STREAMING",
                        accentColor = brand.cyan,
                        containerColor = brand.cyanContainer,
                    )
                }
            }

            // Live Transaction Items
            items(liveTxFeed, key = { it.txHash }) { tx ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("token_tx_card_${tx.txHash.take(8)}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (tx.txType == "BUY" || tx.txType == "MINT_IP") {
                                        brand.emeraldContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                ) {
                                    Text(
                                        text = tx.txType,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (tx.txType == "BUY" || tx.txType == "MINT_IP") {
                                            brand.emerald
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                Text(
                                    text = "${tx.txHash.take(6)}...${tx.txHash.takeLast(4)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            AnimatedAssetStatusBadge(
                                label = tx.verifiedStatus,
                                accentColor = brand.emerald,
                                containerColor = brand.emeraldContainer,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%,.0f", tx.amountTokens)} ANIKA (\$${String.format(Locale.US, "%,.2f", tx.amountUsd)})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = tx.timestampAgo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBoxItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RechartsWebView(
    html: String,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        return false
                    }
                }
            }
        },
        update = { webView ->
            if (webView.tag != html) {
                webView.tag = html
                webView.loadDataWithBaseURL(
                    "https://anika.onchain.local/",
                    html,
                    "text/html",
                    "UTF-8",
                    null,
                )
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun NativeComposeTokenChart(
    series: List<TokenDataPoint>,
    metric: TokenMetricType,
    accentColor: Color,
    gradientBottom: Color,
    modifier: Modifier = Modifier,
) {
    if (series.isEmpty()) return

    val values = series.map {
        when (metric) {
            TokenMetricType.PRICE -> it.value
            TokenMetricType.VOLUME -> it.volume
            TokenMetricType.TX_COUNT -> it.txCount.toDouble()
            TokenMetricType.LIQUIDITY -> it.liquidity
        }
    }
    val minVal = values.minOrNull() ?: 0.0
    val maxVal = values.maxOrNull() ?: 1.0
    val range = (maxVal - minVal).coerceAtLeast(0.0001)

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val stepX = width / (series.size - 1).coerceAtLeast(1)

        val fillPath = Path()
        val linePath = Path()

        fillPath.moveTo(0f, height)

        series.forEachIndexed { i, pt ->
            val v = when (metric) {
                TokenMetricType.PRICE -> pt.value
                TokenMetricType.VOLUME -> pt.volume
                TokenMetricType.TX_COUNT -> pt.txCount.toDouble()
                TokenMetricType.LIQUIDITY -> pt.liquidity
            }
            val x = i * stepX
            val normY = ((v - minVal) / range).toFloat()
            val y = height - (normY * (height * 0.85f))

            if (i == 0) {
                linePath.moveTo(x, y)
                fillPath.lineTo(x, y)
            } else {
                val prevPt = series[i - 1]
                val prevV = when (metric) {
                    TokenMetricType.PRICE -> prevPt.value
                    TokenMetricType.VOLUME -> prevPt.volume
                    TokenMetricType.TX_COUNT -> prevPt.txCount.toDouble()
                    TokenMetricType.LIQUIDITY -> prevPt.liquidity
                }
                val prevX = (i - 1) * stepX
                val prevNormY = ((prevV - minVal) / range).toFloat()
                val prevY = height - (prevNormY * (height * 0.85f))

                val cX1 = (prevX + x) / 2f
                val cY1 = prevY
                val cX2 = (prevX + x) / 2f
                val cY2 = y

                linePath.cubicTo(cX1, cY1, cX2, cY2, x, y)
                fillPath.cubicTo(cX1, cY1, cX2, cY2, x, y)
            }
        }

        fillPath.lineTo(width, height)
        fillPath.close()

        // Draw gradient fill
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.35f),
                    gradientBottom.copy(alpha = 0.05f),
                    Color.Transparent,
                ),
            ),
        )

        // Draw smooth line
        drawPath(
            path = linePath,
            color = accentColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
