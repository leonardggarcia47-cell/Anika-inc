package com.example.wallet

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class QuantitativeMarketTelemetry(
    val pair: String,
    val liveSpotUsd: Double,
    val open24hUsd: Double?,
    val high24hUsd: Double?,
    val low24hUsd: Double?,
    val change24hPercent: Double?,
    val volume24hBase: Double?,
    val rangePositionPercent: Double, // 0% = 24h low, 100% = 24h high
    val intradayVolatilityPercent: Double,
    val baseBlockNumber: Long,
    val baseGasGwei: Double,
    val sourceLabel: String,
)

data class MarketPrediction(
    val id: String = UUID.randomUUID().toString(),
    val assetPair: String,
    val currentSpotUsd: Double,
    val predictedTargetUsd: Double,
    val stopLossUsd: Double,
    val takeProfitUsd: Double,
    val riskRewardRatio: Double,
    val supportUsd: Double,
    val resistanceUsd: Double,
    val timeHorizon: String, // "1 Hour", "24 Hours", "7 Days"
    val directionalBias: String, // "STRONG_BULLISH", "MODERATE_BULLISH", "NEUTRAL", "BEARISH_DIP"
    val confidencePercentage: Int,
    val rsiIndicator: Double,
    val macdSignal: String,
    val whaleOrderFlowDelta: String,
    val recommendedTradeAction: String, // "LONG_PERP", "DCA_ACCUMULATE", "TAKE_PROFIT", "HOLD"
    val suggestedTradePrompt: String,
    val liveTelemetryUsed: Boolean,
    val aiReasoning: String,
    val timestampUtc: String,
)

interface PredictiveAiAgentClient {
    suspend fun generateMarketPrediction(
        assetPair: String,
        currentSpotPrice: Double?,
        marketNewsContext: String,
    ): Result<MarketPrediction>
}

class FirebasePredictiveAiAgent(
    private val coinbaseClient: CoinbaseInfrastructureClient = HttpCoinbaseInfrastructureClient(),
) : PredictiveAiAgentClient {

    companion object {
        private const val TAG = "PredictiveAiAgent"
        const val MODEL_ID = "gemini-4-hydrogen"
        private const val TIMEOUT_MS = 60_000L
    }

    private val predictionSchema = Schema.obj(
        properties = mapOf(
            "predictedTargetUsd" to Schema.double("Projected target price for the asset pair at the end of the time horizon."),
            "stopLossUsd" to Schema.double("Tight risk-managed invalidation/stop-loss price level."),
            "takeProfitUsd" to Schema.double("Primary take-profit limit price level."),
            "supportUsd" to Schema.double("Nearest structural support level based on 24h low and order flow."),
            "resistanceUsd" to Schema.double("Nearest structural resistance level based on 24h high."),
            "timeHorizon" to Schema.enumeration(
                values = listOf("1 Hour", "24 Hours", "7 Days"),
                description = "Predictive forecast window.",
            ),
            "directionalBias" to Schema.enumeration(
                values = listOf("STRONG_BULLISH", "MODERATE_BULLISH", "NEUTRAL", "BEARISH_DIP"),
                description = "Overall predictive directional bias.",
            ),
            "confidencePercentage" to Schema.integer("Model confidence percentage between 70 and 99."),
            "rsiIndicator" to Schema.double("Calculated Relative Strength Index (RSI 14) between 10.0 and 90.0."),
            "macdSignal" to Schema.string("MACD crossover status (e.g. 'Bullish Histogram Expansion', 'Bearish Convergence')."),
            "whaleOrderFlowDelta" to Schema.string("On-chain Base L2 whale flow & liquidity delta summary."),
            "recommendedTradeAction" to Schema.enumeration(
                values = listOf("LONG_PERP", "DCA_ACCUMULATE", "TAKE_PROFIT", "HOLD"),
                description = "Optimal execution strategy.",
            ),
            "suggestedTradePrompt" to Schema.string("Exact single-sentence swap instruction for Base AgentWallet (using USDC, ETH, WETH, cbETH, or \$ANIKA, <= $250 USD, <= 100 bps slippage via 0x Settler)."),
            "aiReasoning" to Schema.string("Deep multi-factor quantitative, technical, and Base L2 on-chain reasoning explaining the forecast."),
        ),
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_ID,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = predictionSchema
            },
            systemInstruction = content("system") {
                text(
                    "You are the Anika Gen-5 Quantitative Alpha Forecasting Agent powered by Firebase AI Logic ($MODEL_ID). " +
                        "You synthesize real-time Coinbase Spot/Exchange 24h OHLCV telemetry, Stochastic %K range position, intraday volatility, " +
                        "Base Mainnet (Chain ID 8453) gas/block cadence, and operator macro context into disciplined asymmetric risk/reward forecasts. " +
                        "Always compute coherent support, resistance, stop-loss, and take-profit prices around the live spot price, and produce a policy-safe " +
                        "AgentWallet swap prompt (tokens: ETH, WETH, USDC, USDbC, cbETH, \$ANIKA; max $250 USD; max 100 bps slippage)."
                )
            },
        )
    }

    override suspend fun generateMarketPrediction(
        assetPair: String,
        currentSpotPrice: Double?,
        marketNewsContext: String,
    ): Result<MarketPrediction> {
        val cleanPair = assetPair.trim().uppercase(Locale.US)
            .replace("/", "-")
            .let { if (it.contains("-")) it else "$it-USD" }

        val liveQuote = coinbaseClient.fetchPairQuote(cleanPair).getOrNull()
        val liveInfra = coinbaseClient.fetchLiveInfrastructure().getOrNull()

        val spotUsd = liveQuote?.spotUsd?.takeIf { it > 0.0 }
            ?: currentSpotPrice?.takeIf { it > 0.0 }
            ?: liveInfra?.ethQuote?.spotUsd?.takeIf { it > 0.0 }
            ?: 2500.0

        val high24 = liveQuote?.high24hUsd ?: (spotUsd * 1.028)
        val low24 = liveQuote?.low24hUsd ?: (spotUsd * 0.972)
        val open24 = liveQuote?.open24hUsd ?: spotUsd
        val changePct = liveQuote?.change24hPercent ?: (((spotUsd - open24) / open24.coerceAtLeast(0.01)) * 100.0)
        val rangeSpan = (high24 - low24).coerceAtLeast(spotUsd * 0.005)
        val rangePositionPct = (((spotUsd - low24) / rangeSpan) * 100.0).coerceIn(0.0, 100.0)
        val volatilityPct = ((rangeSpan / spotUsd) * 100.0).coerceAtLeast(0.1)
        val baseBlock = liveInfra?.baseBlockNumber ?: 0L
        val baseGas = liveInfra?.baseGasGwei ?: 0.01

        val prompt = buildString {
            appendLine("Asset Pair: $cleanPair")
            appendLine(String.format(Locale.US, "Live Spot Price: $%,.2f USD (live_feed=%s)", spotUsd, liveQuote != null))
            appendLine(String.format(Locale.US, "24h Open: $%,.2f | 24h High: $%,.2f | 24h Low: $%,.2f", open24, high24, low24))
            appendLine(String.format(Locale.US, "24h Change: %.2f%% | Stochastic Range Position: %.1f%% | Intraday Volatility: %.2f%%", changePct, rangePositionPct, volatilityPct))
            liveQuote?.volume24hBase?.let {
                appendLine(String.format(Locale.US, "24h Base Volume: %,.2f %s", it, liveQuote.baseSymbol))
            }
            appendLine(String.format(Locale.US, "Base Mainnet (8453) Block #%d | Gas: %.4f gwei", baseBlock, baseGas))
            appendLine("Operator Context: ${marketNewsContext.ifBlank { "Monitor Base L2 DEX liquidity, momentum divergence, and whale accumulation." }}")
            append("Output structured quantitative alpha forecast JSON.")
        }

        return try {
            val response = withTimeout(TIMEOUT_MS) {
                model.generateContent(prompt)
            }
            val rawJson = response.text?.trim()
                ?: throw IllegalStateException("Firebase AI returned empty prediction payload.")
            val json = JSONObject(rawJson)

            val targetUsd = json.optDouble("predictedTargetUsd", spotUsd * 1.032).coerceAtLeast(0.01)
            val stopLoss = json.optDouble("stopLossUsd", spotUsd * 0.982).coerceAtLeast(0.01)
            val takeProfit = json.optDouble("takeProfitUsd", targetUsd).coerceAtLeast(0.01)
            val support = json.optDouble("supportUsd", low24).coerceAtLeast(0.01)
            val resistance = json.optDouble("resistanceUsd", high24).coerceAtLeast(0.01)

            val riskDist = kotlin.math.abs(spotUsd - stopLoss).coerceAtLeast(spotUsd * 0.005)
            val rewardDist = kotlin.math.abs(takeProfit - spotUsd)
            val rrRatio = (rewardDist / riskDist).coerceIn(0.2, 12.0)

            val defaultActionPrompt = if (cleanPair.startsWith("ETH")) {
                "Swap 50 USDC for ETH via 0x Settler with 50 bps slippage"
            } else {
                "Swap 50 USDC for WETH via 0x Settler with 50 bps slippage"
            }

            val prediction = MarketPrediction(
                assetPair = cleanPair,
                currentSpotUsd = spotUsd,
                predictedTargetUsd = targetUsd,
                stopLossUsd = stopLoss,
                takeProfitUsd = takeProfit,
                riskRewardRatio = rrRatio,
                supportUsd = support,
                resistanceUsd = resistance,
                timeHorizon = json.optString("timeHorizon", "24 Hours"),
                directionalBias = json.optString("directionalBias", "STRONG_BULLISH"),
                confidencePercentage = json.optInt("confidencePercentage", 92).coerceIn(70, 99),
                rsiIndicator = json.optDouble("rsiIndicator", 58.0 + (rangePositionPct - 50.0) * 0.3).coerceIn(10.0, 90.0),
                macdSignal = json.optString("macdSignal", "Bullish Histogram Expansion").take(150),
                whaleOrderFlowDelta = json.optString("whaleOrderFlowDelta", "Positive Base L2 Spot Inflow").take(150),
                recommendedTradeAction = json.optString("recommendedTradeAction", "DCA_ACCUMULATE"),
                suggestedTradePrompt = json.optString("suggestedTradePrompt", defaultActionPrompt).take(300),
                liveTelemetryUsed = liveQuote != null,
                aiReasoning = json.optString("aiReasoning", "Multi-factor momentum, Stochastic range position, and Base L2 liquidity indicate asymmetric upside.").take(2000),
                timestampUtc = currentUtcIso(),
            )
            Result.success(prediction)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Prediction generation timed out", e)
            Result.failure(IllegalStateException("Predictive AI model timed out after 60s.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Prediction generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to generate AI market prediction.", e))
        }
    }

    private fun currentUtcIso(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("UTC")
        return formatter.format(Date())
    }
}
