package com.example.wallet

import android.util.Log
import com.example.data.model.TradingSkill
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

interface TradingSkillGeneratorClient {
    suspend fun generateCoinbaseTradingSkill(
        operatorGoal: String,
        infrastructure: CoinbaseInfrastructureSnapshot?,
        fallbackEthUsdPrice: Double,
        userId: String,
    ): Result<TradingSkill>
}

class FirebaseTradingSkillGenerator : TradingSkillGeneratorClient {

    companion object {
        private const val TAG = "Gen5CoinbaseSkill"
        const val MODEL_ID = "gemini-4-hydrogen"
        private const val TIMEOUT_MS = 60_000L
    }

    private val skillSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short tactical title for the Coinbase + Base trading skill."),
            "pair" to Schema.enumeration(
                values = listOf("ETH-USD", "USDC/ETH", "USDC/WETH", "USDC/cbETH", "ETH/USDC", "BASE/DEPLOY"),
                description = "Primary trading pair or BASE/DEPLOY for smart contract deployment skills on Base Mainnet.",
            ),
            "strategySummary" to Schema.string("Concise 1-2 sentence strategy or contract blueprint explanation grounded in live Coinbase and Base telemetry."),
            "coinbaseTriggerRule" to Schema.string("Explicit trigger condition referencing Coinbase spot price, 24h range, or Base L2 gas ceiling."),
            "baseChainCondition" to Schema.string("Explicit Base L2 execution check such as gas <= 0.05 gwei and 0x Settler or CREATE check."),
            "suggestedInstruction" to Schema.string("Exact single-sentence prompt for AgentWallet propose_trade, OR 'DEPLOY_CONTRACT|<TEMPLATE_KEY>|<ContractName>|<TAG>' when deploying a smart contract."),
            "riskLevel" to Schema.enumeration(
                values = listOf("CONSERVATIVE", "BALANCED", "TACTICAL"),
                description = "Risk classification tier.",
            ),
            "maxTradeUsd" to Schema.double("Recommended per-trade or gas budget USD cap between 25.0 and 250.0."),
            "maxSlippageBps" to Schema.integer("Recommended max slippage in basis points between 25 and 100."),
        ),
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_ID,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = skillSchema
            },
            systemInstruction = content("system") {
                text(
                    "You are the Anika Gen-5 Coinbase & Smart Contract Skill Engine running on zero-key Firebase AI Logic ($MODEL_ID). " +
                        "Synthesize a practical, policy-compliant Base Mainnet (Chain ID 8453) trading or smart-contract deployment skill from live telemetry. " +
                        "For swaps/trades, every suggestedInstruction must respect AgentWallet guardrails: allowed tokens [ETH, WETH, USDC, USDbC, cbETH, \$ANIKA], max trade <= $250 USD, max slippage <= 100 bps, via Base 0x Settler. " +
                        "When the operator asks to deploy a smart contract, set pair='BASE/DEPLOY', riskLevel='CONSERVATIVE', and suggestedInstruction='DEPLOY_CONTRACT|<TEMPLATE_KEY>|<ContractName>|<TAG>' where TEMPLATE_KEY is one of ANIKA_ERC20_TOKEN, GARCIA_AUDIO_IP_NFT, ANIKA_ROYALTY_SPLITTER, COORDINATE_REGISTRY, or ELECTRIC_LAMBORGHINI_RWA."
                )
            },
        )
    }

    override suspend fun generateCoinbaseTradingSkill(
        operatorGoal: String,
        infrastructure: CoinbaseInfrastructureSnapshot?,
        fallbackEthUsdPrice: Double,
        userId: String,
    ): Result<TradingSkill> {
        val cleanGoal = operatorGoal.trim().ifEmpty {
            "Build a low-slippage ETH/USDC accumulation skill tuned to current Coinbase Spot and Base L2 gas."
        }
        val ethSpot = infrastructure?.ethQuote?.spotUsd ?: fallbackEthUsdPrice
        val btcSpot = infrastructure?.btcSpotUsd ?: 0.0
        val solSpot = infrastructure?.solSpotUsd ?: 0.0
        val high24 = infrastructure?.ethQuote?.high24hUsd
        val low24 = infrastructure?.ethQuote?.low24hUsd
        val change24 = infrastructure?.ethQuote?.change24hPercent
        val blockNum = infrastructure?.baseBlockNumber ?: 0L
        val gasGwei = infrastructure?.baseGasGwei ?: 0.02

        val prompt = buildString {
            appendLine("Operator Goal: $cleanGoal")
            appendLine(String.format(Locale.US, "Live Coinbase ETH-USD Spot: $%,.2f", ethSpot))
            if (btcSpot > 0.0) appendLine(String.format(Locale.US, "Live Coinbase BTC-USD Spot: $%,.2f", btcSpot))
            if (solSpot > 0.0) appendLine(String.format(Locale.US, "Live Coinbase SOL-USD Spot: $%,.2f", solSpot))
            if (high24 != null && low24 != null) {
                appendLine(String.format(Locale.US, "Coinbase ETH 24h Range: $%,.2f - $%,.2f", low24, high24))
            }
            if (change24 != null) {
                appendLine(String.format(Locale.US, "Coinbase ETH 24h Change: %.2f%%", change24))
            }
            appendLine("Base Mainnet Block: $blockNum • Gas Price: ${String.format(Locale.US, "%.4f", gasGwei)} gwei")
            append("Output a structured trading skill ready to convey to the operator's Android AgentWallet.")
        }

        return try {
            val response = withTimeout(TIMEOUT_MS) {
                model.generateContent(prompt)
            }
            val rawJson = response.text?.trim()
                ?: throw IllegalStateException("Firebase AI returned an empty skill payload.")
            val json = JSONObject(rawJson)
            val skill = TradingSkill(
                id = "skill-${UUID.randomUUID().toString().take(12)}",
                userId = userId,
                title = json.optString("title", "Anika Coinbase Skill").trim().take(160),
                pair = json.optString("pair", "USDC/ETH").trim().take(40),
                strategySummary = json.optString("strategySummary", cleanGoal).trim().take(2000),
                coinbaseTriggerRule = json.optString(
                    "coinbaseTriggerRule",
                    String.format(Locale.US, "Coinbase ETH-USD <= $%,.2f", ethSpot),
                ).trim().take(600),
                baseChainCondition = json.optString(
                    "baseChainCondition",
                    "Base L2 block #$blockNum • Gas < 0.05 gwei via 0x Settler",
                ).trim().take(600),
                suggestedInstruction = json.optString(
                    "suggestedInstruction",
                    "Swap 50 USDC for ETH via 0x Settler with 50 bps slippage",
                ).trim().take(600),
                riskLevel = json.optString("riskLevel", "BALANCED").uppercase(Locale.US).let {
                    if (it in setOf("CONSERVATIVE", "BALANCED", "TACTICAL")) it else "BALANCED"
                },
                maxTradeUsd = json.optDouble("maxTradeUsd", 150.0).coerceIn(25.0, 250.0),
                maxSlippageBps = json.optInt("maxSlippageBps", 75).coerceIn(25, 100),
                conveyedToPhone = false,
                coinbaseSpotSnapshot = ethSpot,
                modelId = MODEL_ID,
            )
            Result.success(skill)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Skill synthesis timed out", e)
            Result.failure(IllegalStateException("Gen-5 skill synthesis timed out after 60s.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Skill synthesis failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to generate Coinbase skill.", e))
        }
    }
}
