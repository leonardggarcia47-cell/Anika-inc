package com.example.analytics

import com.example.data.model.AnikaSeedData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class TokenChartTimeframe(
    val label: String,
    val pointsCount: Int,
    val intervalLabel: String,
) {
    ONE_HOUR("1H", 12, "5m"),
    TWENTY_FOUR_HOURS("24H", 24, "1h"),
    SEVEN_DAYS("7D", 14, "12h"),
    THIRTY_DAYS("30D", 30, "1d"),
    ONE_YEAR("1Y", 24, "15d"),
    ALL("ALL", 36, "1mo"),
}

enum class TokenMetricType(
    val label: String,
    val unitPrefix: String,
    val unitSuffix: String,
) {
    PRICE("Price", "$", ""),
    VOLUME("Volume", "$", ""),
    TX_COUNT("Tx Count", "", " txs"),
    LIQUIDITY("Liquidity", "$", ""),
}

data class BaseIpTokenSummary(
    val tokenSymbol: String = "ANIKA",
    val tokenName: String = "Anika Intellectual Property Token",
    val tokenAddress: String = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
    val network: String = "Base Mainnet (Chain ID 8453)",
    val currentPriceUsd: Double = 3.42,
    val priceChange24hPercent: Double = 14.85,
    val marketCapUsd: Double = 34_200_000.0,
    val fullyDilutedValuationUsd: Double = 85_500_000.0,
    val volume24hUsd: Double = 1_842_500.0,
    val liquidityPoolUsd: Double = 4_920_000.0,
    val tokenVelocity: Double = 0.38,
    val holderCount: Int = 1_428,
    val totalTransactions24h: Int = 2_891,
    val baseAverageGasGwei: Double = 0.0042,
    val lastUpdatedUtc: String = "2026-12-10T15:00:00Z",
)

data class TokenDataPoint(
    val timestampLabel: String,
    val value: Double,
    val volume: Double,
    val txCount: Int,
    val liquidity: Double,
)

data class BaseIpTxRecord(
    val txHash: String,
    val txType: String, // BUY, SELL, TRANSFER, STAKE, MINT_IP
    val fromAddress: String,
    val toAddress: String,
    val amountTokens: Double,
    val amountUsd: Double,
    val feeEth: Double,
    val timestampAgo: String,
    val verifiedStatus: String, // VERIFIED, CONFIRMED
)

data class TxBreakdownMetrics(
    val buyCount: Int,
    val sellCount: Int,
    val transferCount: Int,
    val buyVolumeUsd: Double,
    val sellVolumeUsd: Double,
    val transferVolumeUsd: Double,
    val buyPressureRatio: Double,
)

object BaseIpTokenAnalyticsEngine {

    fun defaultTokenSummary(): BaseIpTokenSummary {
        val now = currentUtcTimestamp()
        return BaseIpTokenSummary(
            tokenSymbol = "ANIKA",
            tokenName = "Anika Intellectual Property Token",
            tokenAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
            network = "Base Mainnet (Chain ID 8453)",
            currentPriceUsd = 3.42,
            priceChange24hPercent = 14.85,
            marketCapUsd = 34_200_000.0,
            fullyDilutedValuationUsd = 85_500_000.0,
            volume24hUsd = 1_842_500.0,
            liquidityPoolUsd = 4_920_000.0,
            tokenVelocity = 0.38,
            holderCount = 1_428,
            totalTransactions24h = 2_891,
            baseAverageGasGwei = 0.0042,
            lastUpdatedUtc = now,
        )
    }

    fun generateTimeSeries(
        timeframe: TokenChartTimeframe,
        basePrice: Double = 3.42,
    ): List<TokenDataPoint> {
        val count = timeframe.pointsCount
        val points = mutableListOf<TokenDataPoint>()

        for (i in 0 until count) {
            val progress = i.toDouble() / (count - 1).coerceAtLeast(1)
            // Organic crypto wave simulation with subtle upward drift
            val wave = sin(progress * Math.PI * 2.8) * 0.18 +
                cos(progress * Math.PI * 5.2) * 0.08 +
                (progress * 0.22)
            val price = (basePrice * (0.88 + wave)).coerceAtLeast(0.10)
            val volume = 45_000.0 + (abs(wave) * 120_000.0) + (progress * 65_000.0)
            val txCount = (35 + (abs(wave) * 95) + (i * 3)).toInt()
            val liquidity = 4_200_000.0 + (progress * 720_000.0)

            val label = when (timeframe) {
                TokenChartTimeframe.ONE_HOUR -> "${i * 5}m"
                TokenChartTimeframe.TWENTY_FOUR_HOURS -> String.format(Locale.US, "%02d:00", i)
                TokenChartTimeframe.SEVEN_DAYS -> {
                    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                    val dayIdx = (i / 2) % days.size
                    val half = if (i % 2 == 0) "AM" else "PM"
                    "${days[dayIdx]} $half"
                }
                TokenChartTimeframe.THIRTY_DAYS -> "D${i + 1}"
                TokenChartTimeframe.ONE_YEAR -> "M${(i % 12) + 1}"
                TokenChartTimeframe.ALL -> "Q${(i % 4) + 1} '${24 + (i / 8)}"
            }

            points.add(
                TokenDataPoint(
                    timestampLabel = label,
                    value = price,
                    volume = volume,
                    txCount = txCount,
                    liquidity = liquidity,
                ),
            )
        }
        return points
    }

    fun generateLiveTransactionFeed(): List<BaseIpTxRecord> {
        return listOf(
            BaseIpTxRecord(
                txHash = "0x7f9a2b8c4d1e3f5a6b7c8d9e0f1a2b3c4d5e6f7a",
                txType = "BUY",
                fromAddress = "0x89205A3A3b2A55384E48b77Ec81699f7d45FfF3e",
                toAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                amountTokens = 12_500.0,
                amountUsd = 42_750.0,
                feeEth = 0.00012,
                timestampAgo = "18s ago",
                verifiedStatus = "VERIFIED",
            ),
            BaseIpTxRecord(
                txHash = "0x3e1d5c7b9a2f4e6d8c0b2a4f6e8d0c2b4a6f8e0d",
                txType = "MINT_IP",
                fromAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                toAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                amountTokens = 50_000.0,
                amountUsd = 171_000.0,
                feeEth = 0.00028,
                timestampAgo = "1m ago",
                verifiedStatus = "VERIFIED",
            ),
            BaseIpTxRecord(
                txHash = "0x1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d7e8f9a0b",
                txType = "BUY",
                fromAddress = "0x4b20993Bc481177ec7E8f571ceCaE8A9e22C02db",
                toAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                amountTokens = 5_200.0,
                amountUsd = 17_784.0,
                feeEth = 0.00009,
                timestampAgo = "3m ago",
                verifiedStatus = "VERIFIED",
            ),
            BaseIpTxRecord(
                txHash = "0x9f8e7d6c5b4a3f2e1d0c9b8a7f6e5d4c3b2a1f0e",
                txType = "STAKE",
                fromAddress = "0x78731D3Ca6b7E34aC0F824c42a7cC18A495cabaB",
                toAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                amountTokens = 20_000.0,
                amountUsd = 68_400.0,
                feeEth = 0.00015,
                timestampAgo = "6m ago",
                verifiedStatus = "CONFIRMED",
            ),
            BaseIpTxRecord(
                txHash = "0x5c4d3e2f1a0b9c8d7e6f5a4b3c2d1e0f9a8b7c6d",
                txType = "SELL",
                fromAddress = "0x617F2E2fD72FD985Ea3002f7827299a957c5A898",
                toAddress = "0x1111111254fb6c44bac0bed2854e76f90643097d",
                amountTokens = 3_100.0,
                amountUsd = 10_602.0,
                feeEth = 0.00011,
                timestampAgo = "11m ago",
                verifiedStatus = "VERIFIED",
            ),
            BaseIpTxRecord(
                txHash = "0x2b3c4d5e6f7a8b9c0d1e2f3a4b5c6d7e8f9a0b1c",
                txType = "TRANSFER",
                fromAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                toAddress = "0x3C44CdDdB6a900fa2b585dd299e03d12FA4293BC",
                amountTokens = 8_000.0,
                amountUsd = 27_360.0,
                feeEth = 0.00008,
                timestampAgo = "18m ago",
                verifiedStatus = "VERIFIED",
            ),
        )
    }

    fun calculateBreakdown(txList: List<BaseIpTxRecord>): TxBreakdownMetrics {
        var buyCount = 0
        var sellCount = 0
        var transferCount = 0
        var buyVol = 0.0
        var sellVol = 0.0
        var transferVol = 0.0

        for (tx in txList) {
            when (tx.txType) {
                "BUY", "MINT_IP" -> {
                    buyCount++
                    buyVol += tx.amountUsd
                }
                "SELL" -> {
                    sellCount++
                    sellVol += tx.amountUsd
                }
                else -> {
                    transferCount++
                    transferVol += tx.amountUsd
                }
            }
        }
        val totalTradeVol = (buyVol + sellVol).coerceAtLeast(1.0)
        val buyPressure = buyVol / totalTradeVol

        return TxBreakdownMetrics(
            buyCount = buyCount,
            sellCount = sellCount,
            transferCount = transferCount,
            buyVolumeUsd = buyVol,
            sellVolumeUsd = sellVol,
            transferVolumeUsd = transferVol,
            buyPressureRatio = buyPressure,
        )
    }

    fun generateRechartsHtml(
        summary: BaseIpTokenSummary,
        dataPoints: List<TokenDataPoint>,
        metric: TokenMetricType,
        timeframe: TokenChartTimeframe,
    ): String {
        val jsonPoints = buildString {
            append("[")
            dataPoints.forEachIndexed { idx, pt ->
                val metricVal = when (metric) {
                    TokenMetricType.PRICE -> pt.value
                    TokenMetricType.VOLUME -> pt.volume
                    TokenMetricType.TX_COUNT -> pt.txCount.toDouble()
                    TokenMetricType.LIQUIDITY -> pt.liquidity
                }
                append("{")
                append("\"name\":\"${pt.timestampLabel}\",")
                append("\"val\":${String.format(Locale.US, "%.4f", metricVal)},")
                append("\"volume\":${String.format(Locale.US, "%.2f", pt.volume)},")
                append("\"tx\":${pt.txCount}")
                append("}")
                if (idx < dataPoints.size - 1) append(",")
            }
            append("]")
        }

        val values = dataPoints.map {
            when (metric) {
                TokenMetricType.PRICE -> it.value
                TokenMetricType.VOLUME -> it.volume
                TokenMetricType.TX_COUNT -> it.txCount.toDouble()
                TokenMetricType.LIQUIDITY -> it.liquidity
            }
        }
        val minVal = values.minOrNull() ?: 1.0
        val maxVal = values.maxOrNull() ?: 10.0
        val range = (maxVal - minVal).coerceAtLeast(0.0001)

        // Generate SVG Path for offline / instantaneous preview
        val svgWidth = 600.0
        val svgHeight = 220.0
        val padding = 20.0
        val chartW = svgWidth - (padding * 2)
        val chartH = svgHeight - (padding * 2)

        val polyPoints = buildString {
            dataPoints.forEachIndexed { i, pt ->
                val v = when (metric) {
                    TokenMetricType.PRICE -> pt.value
                    TokenMetricType.VOLUME -> pt.volume
                    TokenMetricType.TX_COUNT -> pt.txCount.toDouble()
                    TokenMetricType.LIQUIDITY -> pt.liquidity
                }
                val x = padding + (i.toDouble() / (dataPoints.size - 1).coerceAtLeast(1)) * chartW
                val normY = (v - minVal) / range
                val y = padding + chartH - (normY * chartH)
                append(String.format(Locale.US, "%.1f,%.1f ", x, y))
            }
        }.trim()

        val areaPoints = "$padding,${padding + chartH} $polyPoints ${padding + chartW},${padding + chartH}"

        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8"/>
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
  <title>Anika Base IP Token Analytics</title>
  <!-- Load React and Recharts from CDN with fallback -->
  <script src="https://cdnjs.cloudflare.com/ajax/libs/react/18.2.0/umd/react.production.min.js"></script>
  <script src="https://cdnjs.cloudflare.com/ajax/libs/react-dom/18.2.0/umd/react-dom.production.min.js"></script>
  <script src="https://cdnjs.cloudflare.com/ajax/libs/recharts/2.12.7/Recharts.min.js"></script>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body {
      background-color: #050811;
      color: #FFFFFF;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      overflow-x: hidden;
      padding: 12px;
      -webkit-font-smoothing: antialiased;
    }
    .card {
      background: #0C1222;
      border: 1px solid #1E2B4B;
      border-radius: 14px;
      padding: 16px;
      margin-bottom: 12px;
      box-shadow: 0 4px 20px rgba(0, 0, 0, 0.4);
    }
    .header-row {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      margin-bottom: 12px;
    }
    .title {
      font-size: 14px;
      color: #94A3B8;
      text-transform: uppercase;
      letter-spacing: 0.5px;
    }
    .price-headline {
      font-size: 26px;
      font-weight: 800;
      color: #FFFFFF;
      display: flex;
      align-items: baseline;
      gap: 8px;
    }
    .badge {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 4px 10px;
      border-radius: 20px;
      font-size: 12px;
      font-weight: 700;
    }
    .badge-green {
      background: rgba(52, 211, 153, 0.15);
      border: 1px solid #34D399;
      color: #34D399;
    }
    .pulse-dot {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: #34D399;
      animation: pulse 1.8s infinite ease-in-out;
    }
    @keyframes pulse {
      0% { transform: scale(0.9); opacity: 0.6; box-shadow: 0 0 0 0 rgba(52, 211, 153, 0.7); }
      70% { transform: scale(1.1); opacity: 1; box-shadow: 0 0 0 6px rgba(52, 211, 153, 0); }
      100% { transform: scale(0.9); opacity: 0.6; box-shadow: 0 0 0 0 rgba(52, 211, 153, 0); }
    }
    .chart-container {
      width: 100%;
      height: 240px;
      position: relative;
    }
    .chart-svg {
      width: 100%;
      height: 100%;
      display: block;
    }
    .stats-grid {
      display: grid;
      grid-template-columns: repeat(2, 1fr);
      gap: 10px;
      margin-top: 10px;
    }
    .stat-box {
      background: #141E36;
      border: 1px solid #1E2B4B;
      border-radius: 10px;
      padding: 10px 12px;
    }
    .stat-label {
      font-size: 11px;
      color: #94A3B8;
      margin-bottom: 4px;
    }
    .stat-val {
      font-size: 14px;
      font-weight: 700;
      color: #38BDF8;
      font-family: monospace;
    }
    .network-pill {
      display: inline-block;
      background: #1E3A8A;
      color: #93C5FD;
      font-size: 10px;
      font-weight: 600;
      padding: 2px 8px;
      border-radius: 6px;
      margin-top: 4px;
    }
  </style>
</head>
<body>
  <div class="card">
    <div class="header-row">
      <div>
        <div class="title">${summary.tokenName} (${summary.tokenSymbol})</div>
        <div class="price-headline">
          $${String.format(Locale.US, "%.2f", summary.currentPriceUsd)}
          <span style="font-size:13px; color:#94A3B8; font-weight:normal;">USD</span>
        </div>
        <div class="network-pill">${summary.network}</div>
      </div>
      <div class="badge badge-green">
        <div class="pulse-dot"></div>
        +${String.format(Locale.US, "%.2f", summary.priceChange24hPercent)}% (24H)
      </div>
    </div>

    <!-- Recharts React Mount Point -->
    <div id="recharts-root" class="chart-container">
      <!-- Fallback High-Fidelity SVG Chart renders immediately -->
      <svg class="chart-svg" viewBox="0 0 $svgWidth $svgHeight" preserveAspectRatio="none">
        <defs>
          <linearGradient id="anikaGradient" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stop-color="#2563EB" stop-opacity="0.45"/>
            <stop offset="60%" stop-color="#38BDF8" stop-opacity="0.15"/>
            <stop offset="100%" stop-color="#050811" stop-opacity="0.0"/>
          </linearGradient>
          <linearGradient id="strokeGradient" x1="0%" y1="0%" x2="100%" y2="0%">
            <stop offset="0%" stop-color="#2563EB"/>
            <stop offset="50%" stop-color="#38BDF8"/>
            <stop offset="100%" stop-color="#34D399"/>
          </linearGradient>
        </defs>
        <!-- Horizontal grid guides -->
        <line x1="$padding" y1="${padding + (chartH * 0.25)}" x2="${padding + chartW}" y2="${padding + (chartH * 0.25)}" stroke="#1E2B4B" stroke-dasharray="4,4"/>
        <line x1="$padding" y1="${padding + (chartH * 0.50)}" x2="${padding + chartW}" y2="${padding + (chartH * 0.50)}" stroke="#1E2B4B" stroke-dasharray="4,4"/>
        <line x1="$padding" y1="${padding + (chartH * 0.75)}" x2="${padding + chartW}" y2="${padding + (chartH * 0.75)}" stroke="#1E2B4B" stroke-dasharray="4,4"/>

        <!-- Filled Area -->
        <polygon points="$areaPoints" fill="url(#anikaGradient)"/>
        <!-- Continuous Line -->
        <polyline points="$polyPoints" fill="none" stroke="url(#strokeGradient)" stroke-width="2.5" stroke-linejoin="round"/>
      </svg>
    </div>

    <div class="stats-grid">
      <div class="stat-box">
        <div class="stat-label">Market Capitalization</div>
        <div class="stat-val">$${String.format(Locale.US, "%,.0f", summary.marketCapUsd)}</div>
      </div>
      <div class="stat-box">
        <div class="stat-label">24h Volume / Velocity</div>
        <div class="stat-val">$${String.format(Locale.US, "%,.0f", summary.volume24hUsd)} (${summary.tokenVelocity}x)</div>
      </div>
      <div class="stat-box">
        <div class="stat-label">Liquidity Pool Depth</div>
        <div class="stat-val">$${String.format(Locale.US, "%,.0f", summary.liquidityPoolUsd)}</div>
      </div>
      <div class="stat-box">
        <div class="stat-label">Holders / Avg Gas</div>
        <div class="stat-val">${summary.holderCount} • ${summary.baseAverageGasGwei} Gwei</div>
      </div>
    </div>
  </div>

  <script>
    // Progressive enhancement: render Recharts if CDN loaded successfully
    (function() {
      if (typeof React === 'undefined' || typeof ReactDOM === 'undefined' || typeof Recharts === 'undefined') {
        return; // Fallback SVG remains visible
      }
      try {
        const { ResponsiveContainer, AreaChart, Area, XAxis, YAxis, Tooltip, CartesianGrid } = Recharts;
        const data = $jsonPoints;

        function App() {
          return React.createElement(ResponsiveContainer, { width: '100%', height: 230 },
            React.createElement(AreaChart, { data: data, margin: { top: 10, right: 10, left: -20, bottom: 0 } },
              React.createElement('defs', null,
                React.createElement('linearGradient', { id: 'rcGrad', x1: '0', y1: '0', x2: '0', y2: '1' },
                  React.createElement('stop', { offset: '5%', stopColor: '#38BDF8', stopOpacity: 0.5 }),
                  React.createElement('stop', { offset: '95%', stopColor: '#2563EB', stopOpacity: 0.0 })
                )
              ),
              React.createElement(CartesianGrid, { strokeDasharray: '3 3', stroke: '#1E2B4B' }),
              React.createElement(XAxis, { dataKey: 'name', stroke: '#64748B', tick: { fontSize: 10 } }),
              React.createElement(YAxis, { stroke: '#64748B', domain: ['auto', 'auto'], tick: { fontSize: 10 } }),
              React.createElement(Tooltip, {
                contentStyle: { backgroundColor: '#0C1222', borderColor: '#38BDF8', borderRadius: 8, fontSize: 12 },
                formatter: (val) => ['${metric.unitPrefix}' + Number(val).toLocaleString() + '${metric.unitSuffix}', '${metric.label}']
              }),
              React.createElement(Area, {
                type: 'monotone',
                dataKey: 'val',
                stroke: '#38BDF8',
                strokeWidth: 2,
                fillOpacity: 1,
                fill: 'url(#rcGrad)'
              })
            )
          );
        }

        const rootEl = document.getElementById('recharts-root');
        if (rootEl) {
          rootEl.innerHTML = '';
          const root = ReactDOM.createRoot(rootEl);
          root.render(React.createElement(App));
        }
      } catch (e) {
        console.error("Recharts fallback active:", e);
      }
    })();
  </script>
</body>
</html>
        """.trimIndent()
    }

    private fun currentUtcTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
