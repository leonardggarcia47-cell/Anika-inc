package com.example.wallet

import com.example.data.model.AnikaSeedData
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale

enum class AgentVolumeTier(
    val label: String,
    val maxTradeUsd: Double,
    val dailySpendLimitUsd: Double,
    val humanApprovalThresholdUsd: Double,
    val maxSlippageBps: Int,
) {
    STANDARD(
        label = "Standard ($250 / $500)",
        maxTradeUsd = 250.0,
        dailySpendLimitUsd = 500.0,
        humanApprovalThresholdUsd = 100.0,
        maxSlippageBps = 100,
    ),
    EXPERT_PRO(
        label = "Expert Pro ($2.5k / $25k)",
        maxTradeUsd = 2_500.0,
        dailySpendLimitUsd = 25_000.0,
        humanApprovalThresholdUsd = 1_500.0,
        maxSlippageBps = 125,
    ),
    INSTITUTIONAL_WHALE(
        label = "Institutional ($10k / $100k)",
        maxTradeUsd = 10_000.0,
        dailySpendLimitUsd = 100_000.0,
        humanApprovalThresholdUsd = 5_000.0,
        maxSlippageBps = 150,
    ),
    MARKET_MAKER_PRO(
        label = "Expanded ($50k / $500k)",
        maxTradeUsd = 50_000.0,
        dailySpendLimitUsd = 500_000.0,
        humanApprovalThresholdUsd = 25_000.0,
        maxSlippageBps = 200,
    ),
}

enum class ExpertTraderStrategyMode(
    val label: String,
    val description: String,
) {
    EXPERT_MULTI_FACTOR(
        label = "Multi-Factor Quant",
        description = "Synthesizes 24h momentum, Stochastic %K range position, volatility, and Base L2 gas windows.",
    ),
    BREAKOUT_MOMENTUM(
        label = "Breakout Momentum",
        description = "Captures high-velocity upside expansions with trailing take-profit and tight stop-loss.",
    ),
    MEAN_REVERSION_SCALP(
        label = "Mean Reversion Scalp",
        description = "Accumulates oversold dips inside 24h range support and scales out into resistance.",
    ),
    USD_CONVERSION_TURBO(
        label = "Fast Token → USD",
        description = "Rapidly rotates tokens (ETH, WETH, cbETH, \$ANIKA) into USDC (USD) using zero-key live Coinbase & Base 8453 feeds.",
    ),
}

data class AllowedRouter(
    val address: String,
    val label: String,
)

data class AgentWalletPolicy(
    val chainId: Long = 8453L,
    val chainName: String = "Base Mainnet",
    val allowedTokens: Set<String> = setOf("ETH", "WETH", "USDC", "USDBC", "CBETH", "CBBTC", "\$ANIKA", "ELAMBO"),
    val allowedSpenders: List<AllowedRouter> = listOf(
        AllowedRouter(
            address = "0x0000000000001fF3684f28c67538d4D072C22734",
            label = "0x AllowanceHolder / Settler (Base)",
        ),
        AllowedRouter(
            address = "0xDef1C0ded9bec7F1a1670819833240f027b25EfF",
            label = "0x Exchange Proxy (Base)",
        ),
        AllowedRouter(
            address = "0x2626664c2603336E57B271c5C0b26F421741e481",
            label = "Uniswap v3 SwapRouter02 (Base)",
        ),
    ),
    val maxTradeUsd: Double = 250.0,
    val dailySpendLimitUsd: Double = 500.0,
    val humanApprovalThresholdUsd: Double = 100.0,
    val maxSlippageBps: Int = 100,
    val payoutAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val payoutLabel: String = "Coinbase Wallet Profile (0x2E85…dF16)",
    val volumeTier: AgentVolumeTier = AgentVolumeTier.STANDARD,
    val strategyMode: ExpertTraderStrategyMode = ExpertTraderStrategyMode.USD_CONVERSION_TURBO,
) {
    val defaultRouterAddress: String
        get() = allowedSpenders.first().address

    fun withVolumeTier(tier: AgentVolumeTier): AgentWalletPolicy = copy(
        volumeTier = tier,
        maxTradeUsd = tier.maxTradeUsd,
        dailySpendLimitUsd = tier.dailySpendLimitUsd,
        humanApprovalThresholdUsd = tier.humanApprovalThresholdUsd,
        maxSlippageBps = tier.maxSlippageBps,
    )

    fun withPayoutAddress(address: String, label: String = "Coinbase Wallet Profile (Base 8453)"): AgentWalletPolicy = copy(
        payoutAddress = address.trim().ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS },
        payoutLabel = label,
    )
}

data class ProposeTradeInput(
    val action: String,
    val token: String,
    val tokenOut: String,
    val amount: String,
    val to: String,
    val slippageBps: Int,
    val reason: String,
)

data class ProposeTradeResult(
    val status: String, // "DENIED", "HELD_FOR_APPROVAL", "SIMULATED_DRY_RUN"
    val allowed: Boolean,
    val heldForHumanApproval: Boolean,
    val dryRun: Boolean,
    val estimatedUsd: Double,
    val normalizedTokenIn: String,
    val normalizedTokenOut: String,
    val normalizedRouter: String,
    val routerLabel: String,
    val payoutAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val verdictReason: String,
    val quoteSummary: String,
) {
    fun toToolResponseJsonObject(): JsonObject = buildJsonObject {
        put("status", JsonPrimitive(status))
        put("allowed", JsonPrimitive(allowed))
        put("held_for_human_approval", JsonPrimitive(heldForHumanApproval))
        put("dry_run", JsonPrimitive(dryRun))
        put("estimated_usd", JsonPrimitive(String.format(Locale.US, "%.2f", estimatedUsd)))
        put("token_in", JsonPrimitive(normalizedTokenIn))
        put("token_out", JsonPrimitive(normalizedTokenOut))
        put("router", JsonPrimitive(normalizedRouter))
        put("router_label", JsonPrimitive(routerLabel))
        put("payout_address", JsonPrimitive(payoutAddress))
        put("verdict", JsonPrimitive(verdictReason))
        put("quote_summary", JsonPrimitive(quoteSummary))
    }
}

object AgentWalletEngine {

    private val ADDRESS_TO_SYMBOL = mapOf(
        "0xeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee" to "ETH",
        "0x4200000000000000000000000000000000000006" to "WETH",
        "0x833589fcd6edb6e08f4c7c32d4f71b54bda02913" to "USDC",
        "0xd9aaec86b65d86f6a7b5b1b0c42ffa531710b6ca" to "USDBC",
        "0x2ae3f1ec7f1f5012cfeab0185bfc7aa3cf0dec22" to "CBETH",
        "0xcbb7c0000ab88b473b1f5afd9ef808440eed33bf" to "CBBTC",
        AnikaSeedData.ANIKA_TOKEN_ADDRESS.lowercase(Locale.US) to "\$ANIKA",
        LeonardGarciaRegistry.ELECTRIC_LAMBORGHINI_DEFAULT.lowercase(Locale.US) to "ELAMBO",
    )

    fun normalizeToken(rawToken: String): String {
        val trimmed = rawToken.trim()
        if (trimmed.isEmpty()) return ""
        val byAddress = ADDRESS_TO_SYMBOL[trimmed.lowercase(Locale.US)]
        if (byAddress != null) return byAddress
        val upper = trimmed.uppercase(Locale.US)
        return when (upper) {
            "ANIKA", "\$ANIKA" -> "\$ANIKA"
            else -> upper
        }
    }

    fun displayTokenSymbol(normalized: String): String {
        return when (normalized) {
            "USDBC" -> "USDbC"
            "CBETH" -> "cbETH"
            "CBBTC" -> "cbBTC"
            else -> normalized
        }
    }

    fun estimateUsd(
        normalizedToken: String,
        amount: Double,
        ethUsdPrice: Double,
        btcUsdPrice: Double = 91_000.0,
    ): Double {
        val unitUsd = when (normalizedToken) {
            "ETH", "WETH" -> ethUsdPrice
            "CBETH" -> ethUsdPrice * 1.07
            "CBBTC" -> btcUsdPrice
            "USDC", "USDBC" -> 1.0
            "\$ANIKA" -> 0.25
            "ELAMBO" -> 25_000.0
            else -> 0.0
        }
        return amount * unitUsd
    }

    fun evaluate(
        input: ProposeTradeInput,
        policy: AgentWalletPolicy = AgentWalletPolicy(),
        ethUsdPrice: Double = 2500.0,
        spentTodayUsd: Double = 0.0,
        liveMode: Boolean = true,
        btcUsdPrice: Double = 91_000.0,
    ): ProposeTradeResult {
        val cleanAction = input.action.trim().lowercase(Locale.US)
        val normIn = normalizeToken(input.token)
        val normOut = normalizeToken(input.tokenOut)
        val cleanRouter = input.to.trim()
        val matchedRouter = policy.allowedSpenders.firstOrNull {
            it.address.equals(cleanRouter, ignoreCase = true)
        }
        val routerLabel = matchedRouter?.label ?: "Unapproved Spender"

        fun denied(verdict: String, estUsd: Double = 0.0): ProposeTradeResult = ProposeTradeResult(
            status = "DENIED",
            allowed = false,
            heldForHumanApproval = false,
            dryRun = false,
            estimatedUsd = estUsd,
            normalizedTokenIn = displayTokenSymbol(normIn.ifBlank { input.token.trim() }),
            normalizedTokenOut = displayTokenSymbol(normOut.ifBlank { input.tokenOut.trim() }),
            normalizedRouter = matchedRouter?.address ?: cleanRouter,
            routerLabel = routerLabel,
            payoutAddress = policy.payoutAddress,
            verdictReason = verdict,
            quoteSummary = "No route built (policy denied).",
        )

        if (cleanAction != "swap") {
            return denied("Policy denied: action '${input.action}' is not allowed; only 'swap' is permitted.")
        }

        val parsedAmount = input.amount.trim().replace(",", "").toDoubleOrNull()
        if (parsedAmount == null || !parsedAmount.isFinite() || parsedAmount <= 0.0) {
            return denied("Policy denied: trade amount '${input.amount}' must be a positive number.")
        }

        if (normIn.isBlank() || normIn !in policy.allowedTokens) {
            return denied("Policy denied: input token '${input.token}' is not in allowed_tokens ${policy.allowedTokens}.")
        }
        if (normOut.isBlank() || normOut !in policy.allowedTokens) {
            return denied("Policy denied: output token '${input.tokenOut}' is not in allowed_tokens ${policy.allowedTokens}.")
        }
        if (normIn == normOut) {
            return denied("Policy denied: input and output tokens must be different (${displayTokenSymbol(normIn)}).")
        }

        if (matchedRouter == null) {
            return denied("Policy denied: spender '$cleanRouter' is outside allowed_spenders whitelist.")
        }

        if (input.slippageBps <= 0 || input.slippageBps > policy.maxSlippageBps) {
            return denied(
                "Policy denied: slippage ${input.slippageBps} bps exceeds max_slippage_bps (${policy.maxSlippageBps} bps).",
            )
        }

        val effectiveEthUsd = if (ethUsdPrice > 0.0) ethUsdPrice else 2500.0
        val effectiveBtcUsd = if (btcUsdPrice > 0.0) btcUsdPrice else 91_000.0
        val estimatedUsd = estimateUsd(normIn, parsedAmount, effectiveEthUsd, effectiveBtcUsd)

        if (estimatedUsd > policy.maxTradeUsd) {
            return denied(
                verdict = String.format(
                    Locale.US,
                    "Policy denied: estimated value $%,.2f exceeds per-trade cap $%,.2f.",
                    estimatedUsd,
                    policy.maxTradeUsd,
                ),
                estUsd = estimatedUsd,
            )
        }

        if (spentTodayUsd + estimatedUsd > policy.dailySpendLimitUsd) {
            return denied(
                verdict = String.format(
                    Locale.US,
                    "Policy denied: $%,.2f trade plus $%,.2f spent today exceeds daily limit $%,.2f.",
                    estimatedUsd,
                    spentTodayUsd,
                    policy.dailySpendLimitUsd,
                ),
                estUsd = estimatedUsd,
            )
        }

        val outUnitUsd = when (normOut) {
            "ETH", "WETH" -> effectiveEthUsd
            "CBETH" -> effectiveEthUsd * 1.07
            "CBBTC" -> effectiveBtcUsd
            "USDC", "USDBC" -> 1.0
            "\$ANIKA" -> 0.25
            "ELAMBO" -> 25_000.0
            else -> 1.0
        }
        val estimatedOutAmount = if (outUnitUsd > 0.0) estimatedUsd / outUnitUsd else 0.0
        val shortPayout = if (policy.payoutAddress.length > 12) {
            "${policy.payoutAddress.take(6)}…${policy.payoutAddress.takeLast(4)}"
        } else {
            policy.payoutAddress
        }
        val quoteSummary = String.format(
            Locale.US,
            "0x Base live quote: %s %s -> %.4f %s (~$%,.2f @ ETH $%,.2f) via %s • slippage %d bps • live payout %s",
            input.amount.trim(),
            displayTokenSymbol(normIn),
            estimatedOutAmount,
            displayTokenSymbol(normOut),
            estimatedUsd,
            effectiveEthUsd,
            matchedRouter.label,
            input.slippageBps,
            shortPayout,
        )

        val needsHumanHold = estimatedUsd > policy.humanApprovalThresholdUsd
        return if (needsHumanHold) {
            val holdReason = if (liveMode) {
                "Held for human co-sign: live high-value execution exceeding safety threshold (payout: $shortPayout)."
            } else {
                "Held for human co-sign: trade amount exceeds \$${policy.humanApprovalThresholdUsd.toInt()} autonomous threshold (payout: $shortPayout)."
            }
            ProposeTradeResult(
                status = "HELD_FOR_APPROVAL",
                allowed = true,
                heldForHumanApproval = true,
                dryRun = !liveMode,
                estimatedUsd = estimatedUsd,
                normalizedTokenIn = displayTokenSymbol(normIn),
                normalizedTokenOut = displayTokenSymbol(normOut),
                normalizedRouter = matchedRouter.address,
                routerLabel = routerLabel,
                payoutAddress = policy.payoutAddress,
                verdictReason = holdReason,
                quoteSummary = quoteSummary,
            )
        } else {
            val isDryRun = !liveMode
            ProposeTradeResult(
                status = if (isDryRun) "SIMULATED_DRY_RUN" else "LIVE_EXECUTION",
                allowed = true,
                heldForHumanApproval = false,
                dryRun = isDryRun,
                estimatedUsd = estimatedUsd,
                normalizedTokenIn = displayTokenSymbol(normIn),
                normalizedTokenOut = displayTokenSymbol(normOut),
                normalizedRouter = matchedRouter.address,
                routerLabel = routerLabel,
                payoutAddress = policy.payoutAddress,
                verdictReason = if (isDryRun) {
                    "Dry-run simulation passed policy check. Autonomous execution allowed under \$${policy.humanApprovalThresholdUsd.toInt()} threshold."
                } else {
                    "Live expert policy check passed — ready for live Base Mainnet broadcast and payout to $shortPayout."
                },
                quoteSummary = quoteSummary,
            )
        }
    }
}
