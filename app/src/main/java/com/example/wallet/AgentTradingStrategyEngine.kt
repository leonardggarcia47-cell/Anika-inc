package com.example.wallet

import com.example.data.model.AnikaSeedData
import java.util.Locale
import kotlin.math.abs

data class MarketTrendAnalysis(
    val pair: String,
    val spotUsd: Double,
    val change24hPercent: Double,
    val high24hUsd: Double?,
    val low24hUsd: Double?,
    val trendSignal: String, // "EXPERT_BREAKOUT_LONG", "BULLISH_MOMENTUM", "OVERSOLD_ACCUMULATION", "BEARISH_DIP", "SIDEWAYS_SCALP"
    val recommendedAction: String, // "ACCUMULATE_ETH", "ACCUMULATE_CBETH", "BREAKOUT_LONG_WETH", "TAKE_PROFIT_USDC", "HOLD"
    val targetTokenIn: String,
    val targetTokenOut: String,
    val suggestedAmountUsd: Double,
    val confidenceScore: Double, // 0.0 to 1.0
    val stochasticRangePct: Double = 50.0,
    val volatilityPct: Double = 2.0,
    val rsiEstimate: Double = 50.0,
    val stopLossUsd: Double = spotUsd * 0.975,
    val takeProfitUsd: Double = spotUsd * 1.045,
    val riskRewardRatio: Double = 1.8,
    val strategyTag: String = "Multi-Factor Quant",
)

data class AutomatedRebalancePlan(
    val strategyName: String,
    val analysis: MarketTrendAnalysis,
    val tradeInput: ProposeTradeInput,
    val payoutAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val expectedValueUsd: Double = analysis.suggestedAmountUsd,
    val verifiedOnChainLogsRequired: Boolean = true,
    val reason: String,
)

object AgentTradingStrategyEngine {

    fun analyzeMarketTrend(
        quote: CoinbasePairQuote,
        portfolioUsdcBalance: Double,
        portfolioEthBalance: Double,
        ethUsdPrice: Double,
    ): MarketTrendAnalysis = analyzeExpertMarketTrend(
        quote = quote,
        policy = AgentWalletPolicy(),
        portfolioUsdcBalance = portfolioUsdcBalance,
        portfolioEthBalance = portfolioEthBalance,
        ethUsdPrice = ethUsdPrice,
        baseGasGwei = 0.02,
    )

    fun analyzeExpertMarketTrend(
        quote: CoinbasePairQuote,
        policy: AgentWalletPolicy,
        portfolioUsdcBalance: Double,
        portfolioEthBalance: Double,
        ethUsdPrice: Double,
        baseGasGwei: Double = 0.02,
    ): MarketTrendAnalysis {
        val spot = quote.spotUsd.takeIf { it > 0.0 } ?: ethUsdPrice
        val high = quote.high24hUsd?.takeIf { it > 0.0 } ?: (spot * 1.025)
        val low = quote.low24hUsd?.takeIf { it > 0.0 } ?: (spot * 0.975)
        val changePct = quote.change24hPercent ?: (((spot - ((high + low) / 2.0)) / spot) * 100.0)

        val rangeSpan = (high - low).coerceAtLeast(spot * 0.005)
        val stochK = (((spot - low) / rangeSpan) * 100.0).coerceIn(0.0, 100.0)
        val volatilityPct = ((rangeSpan / spot) * 100.0).coerceIn(0.25, 25.0)
        val rsiEstimate = (50.0 + (changePct * 3.2) + ((stochK - 50.0) * 0.25)).coerceIn(15.0, 88.0)

        // Gas fee discount multiplier (execute larger size when Base L2 gas is cheap)
        val gasScore = if (baseGasGwei <= 0.08) 1.15 else if (baseGasGwei <= 0.3) 1.0 else 0.85

        // Autonomous trade sizing scales proportionally with VolumeTier
        val autonomousBudget = policy.humanApprovalThresholdUsd.coerceAtMost(policy.maxTradeUsd)
        val expertUnitBase = (autonomousBudget * 0.45 * gasScore).coerceIn(50.0, policy.maxTradeUsd)
        val expertHighConviction = (autonomousBudget * 0.92 * gasScore).coerceIn(100.0, policy.maxTradeUsd)

        val canBuyWithUsdc = portfolioUsdcBalance >= 25.0
        val canTakeProfitEth = portfolioEthBalance >= 0.01

        val signalTuple = when (policy.strategyMode) {
            ExpertTraderStrategyMode.BREAKOUT_MOMENTUM -> when {
                changePct >= 1.5 && stochK >= 58.0 && canBuyWithUsdc ->
                    SignalTuple("EXPERT_BREAKOUT_LONG", "BREAKOUT_LONG_WETH", "USDC", "WETH", expertHighConviction, 0.91)
                changePct <= -2.2 && canBuyWithUsdc ->
                    SignalTuple("OVERSOLD_ACCUMULATION", "ACCUMULATE_CBETH", "USDC", "cbETH", expertUnitBase, 0.84)
                stochK >= 86.0 && changePct >= 3.5 && canTakeProfitEth ->
                    SignalTuple("BULLISH_MOMENTUM", "TAKE_PROFIT_USDC", "ETH", "USDC", expertUnitBase, 0.86)
                canBuyWithUsdc ->
                    SignalTuple("SIDEWAYS_SCALP", "ACCUMULATE_ETH", "USDC", "ETH", expertUnitBase * 0.75, 0.78)
                else ->
                    SignalTuple("SIDEWAYS_STABLE", "HOLD", "USDC", "ETH", 0.0, 0.55)
            }

            ExpertTraderStrategyMode.MEAN_REVERSION_SCALP -> when {
                (stochK <= 35.0 || changePct <= -1.2) && canBuyWithUsdc ->
                    SignalTuple("OVERSOLD_ACCUMULATION", "ACCUMULATE_ETH", "USDC", "ETH", expertHighConviction, 0.90)
                (stochK >= 72.0 || changePct >= 2.2) && canTakeProfitEth ->
                    SignalTuple("BULLISH_MOMENTUM", "TAKE_PROFIT_USDC", "ETH", "USDC", expertHighConviction, 0.87)
                canBuyWithUsdc ->
                    SignalTuple("SIDEWAYS_SCALP", "ACCUMULATE_CBETH", "USDC", "cbETH", expertUnitBase, 0.80)
                else ->
                    SignalTuple("SIDEWAYS_STABLE", "HOLD", "USDC", "ETH", 0.0, 0.55)
            }

            ExpertTraderStrategyMode.EXPERT_MULTI_FACTOR -> when {
                // Oversold bounce inside 24h range + high volume tier
                (stochK <= 42.0 || changePct <= -1.0) && canBuyWithUsdc ->
                    SignalTuple("OVERSOLD_ACCUMULATION", "ACCUMULATE_ETH", "USDC", "ETH", expertHighConviction, 0.93)
                // Breakout expansion above 60% range with positive trend
                (changePct >= 1.2 && stochK in 52.0..82.0) && canBuyWithUsdc ->
                    SignalTuple("EXPERT_BREAKOUT_LONG", "BREAKOUT_LONG_WETH", "USDC", "WETH", expertHighConviction, 0.91)
                // Extended upper range profit lock back to USDC
                (stochK >= 83.0 || changePct >= 3.2) && canTakeProfitEth ->
                    SignalTuple("BULLISH_MOMENTUM", "TAKE_PROFIT_USDC", "ETH", "USDC", expertUnitBase, 0.88)
                // Active expert liquidity rotation on tight consolidation
                canBuyWithUsdc ->
                    SignalTuple("SIDEWAYS_SCALP", "ACCUMULATE_CBETH", "USDC", "cbETH", expertUnitBase, 0.82)
                else ->
                    SignalTuple("SIDEWAYS_STABLE", "HOLD", "USDC", "ETH", 0.0, 0.55)
            }

            ExpertTraderStrategyMode.USD_CONVERSION_TURBO -> when {
                canTakeProfitEth ->
                    SignalTuple("TURBO_USD_CONVERSION", "TAKE_PROFIT_USDC", "ETH", "USDC", expertHighConviction, 0.94)
                else ->
                    SignalTuple("TURBO_USD_CONVERSION", "TAKE_PROFIT_USDC", "WETH", "USDC", expertUnitBase, 0.89)
            }
        }

        val scaledAmount = signalTuple.suggestedUsd.coerceAtMost(policy.maxTradeUsd)
        val slPct = (volatilityPct * 0.65).coerceIn(1.2, 4.5) / 100.0
        val tpPct = (volatilityPct * 1.45).coerceIn(2.6, 9.5) / 100.0
        val isSell = signalTuple.tokenOut == "USDC"
        val stopLoss = if (isSell) spot * (1.0 + slPct) else spot * (1.0 - slPct)
        val takeProfit = if (isSell) spot * (1.0 - tpPct) else spot * (1.0 + tpPct)
        val risk = abs(spot - stopLoss).coerceAtLeast(spot * 0.005)
        val reward = abs(takeProfit - spot)
        val rrRatio = (reward / risk).coerceIn(1.2, 6.0)

        return MarketTrendAnalysis(
            pair = quote.pair,
            spotUsd = spot,
            change24hPercent = changePct,
            high24hUsd = high,
            low24hUsd = low,
            trendSignal = signalTuple.signal,
            recommendedAction = signalTuple.action,
            targetTokenIn = signalTuple.tokenIn,
            targetTokenOut = signalTuple.tokenOut,
            suggestedAmountUsd = scaledAmount,
            confidenceScore = signalTuple.confidence,
            stochasticRangePct = stochK,
            volatilityPct = volatilityPct,
            rsiEstimate = rsiEstimate,
            stopLossUsd = stopLoss,
            takeProfitUsd = takeProfit,
            riskRewardRatio = rrRatio,
            strategyTag = policy.strategyMode.label,
        )
    }

    fun buildRebalancePlan(
        analysis: MarketTrendAnalysis,
        policy: AgentWalletPolicy,
        ethUsdPrice: Double,
    ): AutomatedRebalancePlan? {
        if (analysis.recommendedAction == "HOLD" || analysis.suggestedAmountUsd <= 0.0) {
            return null
        }

        val effectiveEth = ethUsdPrice.takeIf { it > 0.0 } ?: 2500.0
        val boundedUsd = analysis.suggestedAmountUsd.coerceAtMost(policy.maxTradeUsd)
        val amountToken = if (analysis.targetTokenIn.equals("USDC", ignoreCase = true) ||
            analysis.targetTokenIn.equals("USDBC", ignoreCase = true)
        ) {
            String.format(Locale.US, "%.2f", boundedUsd)
        } else {
            val ethAmt = boundedUsd / effectiveEth
            String.format(Locale.US, "%.4f", ethAmt)
        }

        val router = policy.defaultRouterAddress
        val shortPayout = if (policy.payoutAddress.length > 12) {
            "${policy.payoutAddress.take(6)}…${policy.payoutAddress.takeLast(4)}"
        } else {
            policy.payoutAddress
        }

        val tradeInput = ProposeTradeInput(
            action = "swap",
            token = analysis.targetTokenIn,
            tokenOut = analysis.targetTokenOut,
            amount = amountToken,
            to = router,
            slippageBps = 50.coerceAtMost(policy.maxSlippageBps),
            reason = String.format(
                Locale.US,
                "Expert %s [%s]: %s %s->%s | %%K=%.0f%% RSI=%.0f R/R=%.2f | Payout Coinbase Wallet %s",
                analysis.strategyTag,
                analysis.pair,
                analysis.recommendedAction,
                amountToken,
                analysis.targetTokenOut,
                analysis.stochasticRangePct,
                analysis.rsiEstimate,
                analysis.riskRewardRatio,
                shortPayout,
            ),
        )

        return AutomatedRebalancePlan(
            strategyName = "Anika Expert Quant Desk (${policy.volumeTier.label})",
            analysis = analysis,
            tradeInput = tradeInput,
            payoutAddress = policy.payoutAddress,
            expectedValueUsd = boundedUsd,
            verifiedOnChainLogsRequired = true,
            reason = String.format(
                Locale.US,
                "%s (%s) • %s -> %s ($%,.2f) • R/R %.2f:1 • Payout -> Coinbase Wallet (%s)",
                analysis.strategyTag,
                analysis.trendSignal,
                analysis.targetTokenIn,
                analysis.targetTokenOut,
                boundedUsd,
                analysis.riskRewardRatio,
                shortPayout,
            ),
        )
    }

    private data class SignalTuple(
        val signal: String,
        val action: String,
        val tokenIn: String,
        val tokenOut: String,
        val suggestedUsd: Double,
        val confidence: Double,
    )
}
