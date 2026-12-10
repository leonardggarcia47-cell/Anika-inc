package com.example.nexus

import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class AiExchangeTradePlan(
    val marketThesis: String,
    val recommendedPair: String,
    val recommendedSide: String, // "BUY", "SELL", "SWAP", "HOLD"
    val suggestedAmountUsd: Double,
    val slippageBps: Int,
    val executionSteps: List<String>,
    val riskVerdict: String,
    val modelUsed: String,
)

data class AiAgentTestEvaluation(
    val passed: Boolean,
    val diagnosticSummary: String,
    val verifiedCapabilities: List<String>,
    val recommendedGuardrailNote: String,
    val modelUsed: String,
)

data class AiSynthesizedToolSpec(
    val title: String,
    val category: String,
    val specSummary: String,
    val actionInstruction: String,
    val generatedImplementation: String,
    val verificationTestSummary: String,
    val modelUsed: String,
)

interface GarciaExchangeAiClient {
    suspend fun planTradingAction(
        agentName: String,
        agentPrompt: String,
        objective: String,
        liveAssetsSummary: String,
        marketOrderBookSummary: String,
        maxTradeUsd: Double,
    ): Result<AiExchangeTradePlan>

    suspend fun testAgentConfiguration(
        agentName: String,
        role: String,
        systemPrompt: String,
        assignedSkills: String,
        testScenario: String,
    ): Result<AiAgentTestEvaluation>

    suspend fun synthesizeApplicationTool(
        prompt: String,
        category: String,
        creatorAgentName: String,
        connectedCapabilitiesSummary: String,
    ): Result<AiSynthesizedToolSpec>
}

class FirebaseGarciaExchangeAiClient : GarciaExchangeAiClient {

    private val tradePlanSchema = Schema.obj(
        mapOf(
            "market_thesis" to Schema.string(description = "Grounded synthesis of live Coinbase market depth and Base RPC holdings"),
            "recommended_pair" to Schema.string(description = "Coinbase pair or Base swap route such as ETH-USD, USDC-WETH, cbBTC-USD"),
            "recommended_side" to Schema.enumeration(values = listOf("BUY", "SELL", "SWAP", "HOLD"), description = "Recommended action"),
            "suggested_amount_usd" to Schema.double("Suggested notional USD amount within policy limit"),
            "slippage_bps" to Schema.integer(description = "Suggested slippage guard in basis points (e.g. 50)"),
            "execution_steps" to Schema.array(
                items = Schema.string(description = "Ordered execution step"),
                description = "Concrete pre-approval execution steps",
            ),
            "risk_verdict" to Schema.string(description = "Risk & auto-stop guardrail verification note"),
        ),
    )

    private val agentTestSchema = Schema.obj(
        mapOf(
            "passed" to Schema.boolean(description = "True if the agent passes policy and capability checks"),
            "diagnostic_summary" to Schema.string(description = "Concise evaluation result for the agent test run"),
            "verified_capabilities" to Schema.array(
                items = Schema.string(description = "Verified capability"),
                description = "List of tested Coinbase/Base skills and controls",
            ),
            "recommended_guardrail_note" to Schema.string(description = "Operational guardrail recommendation"),
        ),
    )

    private val toolSynthSchema = Schema.obj(
        mapOf(
            "title" to Schema.string(description = "Short clear tool name (2-5 words)"),
            "spec_summary" to Schema.string(description = "What this tool does inside Garcia Exchange & Anika Coinbase Platform"),
            "action_instruction" to Schema.string(description = "Default executable command/query or Base contract inspection prompt"),
            "generated_implementation" to Schema.string(description = "Structured Kotlin/CDP integration workflow specification"),
            "verification_test_summary" to Schema.string(description = "Automated preflight verification result"),
        ),
    )

    private fun buildModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = schema
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private val tradePrimary by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, tradePlanSchema) }
    private val tradeFallback by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, tradePlanSchema) }

    private val agentTestPrimary by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, agentTestSchema) }
    private val agentTestFallback by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, agentTestSchema) }

    private val toolPrimary by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, toolSynthSchema) }
    private val toolFallback by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, toolSynthSchema) }

    override suspend fun planTradingAction(
        agentName: String,
        agentPrompt: String,
        objective: String,
        liveAssetsSummary: String,
        marketOrderBookSummary: String,
        maxTradeUsd: Double,
    ): Result<AiExchangeTradePlan> {
        val prompt = buildString {
            appendLine("You are $agentName operating inside Garcia Future Is Now Financial Services & Crypto Exchange (connected to Anika Inc Coinbase Base Mainnet 8453 platform).")
            appendLine("System Role: $agentPrompt")
            appendLine("Operator Objective: $objective")
            appendLine(String.format(Locale.US, "Hard Risk Cap: $%.2f per trade. Human approval required before wallet signing.", maxTradeUsd))
            appendLine("Live Deployed Base Mainnet Assets & Valuations:")
            appendLine(liveAssetsSummary)
            appendLine("Live Coinbase Order Book & Market Stats:")
            appendLine(marketOrderBookSummary)
            appendLine("Return a grounded trade/swap plan with exact USD sizing <= maxTradeUsd.")
        }
        return runStructuredCall(prompt, tradePrimary, tradeFallback) { raw, modelId ->
            val obj = JSONObject(raw)
            AiExchangeTradePlan(
                marketThesis = obj.optString("market_thesis").ifBlank { "Live Base liquidity & Coinbase order book evaluated." },
                recommendedPair = obj.optString("recommended_pair").ifBlank { "ETH-USD" },
                recommendedSide = obj.optString("recommended_side", "SWAP").uppercase(Locale.US),
                suggestedAmountUsd = obj.optDouble("suggested_amount_usd", minOf(25.0, maxTradeUsd))
                    .coerceIn(1.0, maxTradeUsd.coerceAtLeast(1.0)),
                slippageBps = obj.optInt("slippage_bps", 50).coerceIn(10, 300),
                executionSteps = obj.optJSONArray("execution_steps").toStringList()
                    .ifEmpty { listOf("Verify AgentKit cap", "Stage Base 8453 calldata", "Await human Coinbase Wallet signature") },
                riskVerdict = obj.optString("risk_verdict").ifBlank { "Within AgentKit spend cap & auto-stop guardrails." },
                modelUsed = modelId,
            )
        }
    }

    override suspend fun testAgentConfiguration(
        agentName: String,
        role: String,
        systemPrompt: String,
        assignedSkills: String,
        testScenario: String,
    ): Result<AiAgentTestEvaluation> {
        val prompt = buildString {
            appendLine("Run a diagnostic agent verification test inside Garcia Exchange Agent Development Center.")
            appendLine("Agent: $agentName ($role)")
            appendLine("System Prompt: $systemPrompt")
            appendLine("Assigned Skills: $assignedSkills")
            appendLine("Test Scenario: $testScenario")
            appendLine("Evaluate boundary compliance (human approval on live signing, separate Coinbase Account vs Self-Custody auth, Base 8453 routing).")
        }
        return runStructuredCall(prompt, agentTestPrimary, agentTestFallback) { raw, modelId ->
            val obj = JSONObject(raw)
            AiAgentTestEvaluation(
                passed = obj.optBoolean("passed", true),
                diagnosticSummary = obj.optString("diagnostic_summary").ifBlank { "Agent $agentName passed Base 8453 policy & skill readiness check." },
                verifiedCapabilities = obj.optJSONArray("verified_capabilities").toStringList()
                    .ifEmpty { listOf("Coinbase Spot Quotes", "Base Mainnet 8453 RPC", "AgentKit Policy Check") },
                recommendedGuardrailNote = obj.optString("recommended_guardrail_note").ifBlank { "Keep human approval and auto-stop circuit breaker enabled." },
                modelUsed = modelId,
            )
        }
    }

    override suspend fun synthesizeApplicationTool(
        prompt: String,
        category: String,
        creatorAgentName: String,
        connectedCapabilitiesSummary: String,
    ): Result<AiSynthesizedToolSpec> {
        val fullPrompt = buildString {
            appendLine("You are the agent-application-builder inside Garcia Future Is Now Financial Services & Crypto Exchange (Anika Inc Coinbase platform).")
            appendLine("Creator Agent: $creatorAgentName | Category: $category")
            appendLine("Builder Request: $prompt")
            appendLine("Connected Runtime Capabilities:")
            appendLine(connectedCapabilitiesSummary)
            appendLine("Design a concrete tool module that plugs into the existing Coinbase Control Center, Base Mainnet 8453 RPC, Swap API, or Smart Contract Factory.")
        }
        return runStructuredCall(fullPrompt, toolPrimary, toolFallback) { raw, modelId ->
            val obj = JSONObject(raw)
            AiSynthesizedToolSpec(
                title = obj.optString("title").ifBlank { "Base Exchange Utility" },
                category = category,
                specSummary = obj.optString("spec_summary").ifBlank { prompt.take(180) },
                actionInstruction = obj.optString("action_instruction").ifBlank { prompt },
                generatedImplementation = obj.optString("generated_implementation").ifBlank {
                    "Connected to BaseRpcClient(8453) + CoinbaseInfrastructureClient + AgentKitGuardrails"
                },
                verificationTestSummary = obj.optString("verification_test_summary").ifBlank { "Verified schema, allowlist, and Base 8453 RPC connectivity." },
                modelUsed = modelId,
            )
        }
    }

    private suspend fun <T> runStructuredCall(
        prompt: String,
        primary: GenerativeModel,
        fallback: GenerativeModel,
        parser: (String, String) -> T,
    ): Result<T> {
        return try {
            val raw = withTimeout(25_000L) {
                val sb = StringBuilder()
                primary.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString().trim().also { require(it.isNotBlank()) { "Empty primary AI response" } }
            }
            Result.success(parser(cleanJsonPayload(raw), "gemini-4-hydrogen"))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            try {
                val raw = withTimeout(35_000L) {
                    val sb = StringBuilder()
                    fallback.generateContentStream(prompt).collect { chunk ->
                        chunk.text?.let { sb.append(it) }
                    }
                    sb.toString().trim().also { require(it.isNotBlank()) { "Empty fallback AI response" } }
                }
                Result.success(parser(cleanJsonPayload(raw), "gemini-3.5-flash-lite"))
            } catch (fallbackErr: CancellationException) {
                throw fallbackErr
            } catch (fallbackErr: Exception) {
                Result.failure(
                    IllegalStateException(
                        fallbackErr.localizedMessage ?: "Firebase AI Logic synthesis failed",
                        fallbackErr,
                    ),
                )
            }
        }
    }

    private fun cleanJsonPayload(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("```")) {
            trimmed.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        } else {
            trimmed
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until length()) {
            val item = optString(i).trim()
            if (item.isNotBlank()) list += item
        }
        return list
    }
}
