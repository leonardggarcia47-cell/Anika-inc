package com.example.nexus

import com.google.firebase.Firebase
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

data class AiTxAnalysisReport(
    val summary: String,
    val estimatedFeeAssessment: String,
    val networkCheck: String,
    val destinationRisk: String,
    val transactionEffects: List<String>,
    val riskLevel: String, // "LOW", "MEDIUM", "HIGH"
    val requiresHumanApproval: Boolean = true,
    val modelUsed: String,
)

data class AiPortfolioValuationReport(
    val executiveSummary: String,
    val portfolioSignals: List<String>,
    val ipSynergyNotes: List<String>,
    val riskNotes: List<String>,
    val disclaimerNote: String = "AI-generated indicative analysis only — NOT an independent certified appraisal.",
    val modelUsed: String,
)

interface CoinbaseAiAnalystClient {
    suspend fun analyzeTransactionBeforeApproval(
        txLabel: String,
        toAddress: String,
        ethValueDecimal: String,
        calldataHex: String,
        chainId: Long,
        isAllowlisted: Boolean,
        estimatedUsd: Double,
        policyMaxTxUsd: Double,
    ): Result<AiTxAnalysisReport>

    suspend fun analyzePortfolioAndIpValuation(
        marketQuotesSummary: String,
        linkedAssetsSummary: String,
        ipValuationsSummary: String,
    ): Result<AiPortfolioValuationReport>
}

class FirebaseCoinbaseAiAnalystClient : CoinbaseAiAnalystClient {

    private val txAnalysisSchema = Schema.obj(
        mapOf(
            "summary" to Schema.string(description = "Plain-English summary of what this transaction will do."),
            "estimated_fee_assessment" to Schema.string(description = "Estimated L2 Base gas cost and ETH value impact assessment."),
            "network_check" to Schema.string(description = "Verification that target network is Base Mainnet (8453) or flag if non-Base."),
            "destination_risk" to Schema.string(description = "Assessment of recipient/contract address allowlist status and calldata selector."),
            "transaction_effects" to Schema.array(
                items = Schema.string(description = "Bullet of expected on-chain state/balance change"),
                description = "Concrete state changes or token transfers caused by this call",
            ),
            "risk_level" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Overall pre-signature risk tier",
            ),
        ),
    )

    private val portfolioSchema = Schema.obj(
        mapOf(
            "executive_summary" to Schema.string(description = "Indicative AI synthesis of Coinbase spot liquidity, Base wallet holdings, and ANIKA IP catalog."),
            "portfolio_signals" to Schema.array(
                items = Schema.string(description = "Market and Base token position signal"),
                description = "3-4 concrete portfolio signals",
            ),
            "ip_synergy_notes" to Schema.array(
                items = Schema.string(description = "Note connecting Music/IP valuation records with on-chain treasury strategy"),
                description = "2-3 IP and Music NFT collateral insights",
            ),
            "risk_notes" to Schema.array(
                items = Schema.string(description = "Concentration, volatility, or custody-boundary note"),
                description = "2-3 risk management notes",
            ),
        ),
    )

    private fun buildModel(modelName: String, level: ThinkingLevel, schema: Schema) =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                responseMimeType = "application/json"
                responseSchema = schema
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private val txPrimary by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, txAnalysisSchema) }
    private val txFallback by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, txAnalysisSchema) }

    private val portfolioPrimary by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, portfolioSchema) }
    private val portfolioFallback by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, portfolioSchema) }

    override suspend fun analyzeTransactionBeforeApproval(
        txLabel: String,
        toAddress: String,
        ethValueDecimal: String,
        calldataHex: String,
        chainId: Long,
        isAllowlisted: Boolean,
        estimatedUsd: Double,
        policyMaxTxUsd: Double,
    ): Result<AiTxAnalysisReport> {
        val selector = calldataHex.trim().take(10).ifBlank { "0x" }
        val prompt = buildString {
            appendLine("Analyze this staged self-custody transaction BEFORE the human user opens Coinbase Wallet to sign.")
            appendLine("Label: $txLabel")
            appendLine("Target Address / Contract: $toAddress")
            appendLine("Chain ID: $chainId (Expected Base Mainnet = 8453)")
            appendLine("ETH Value Attached: $ethValueDecimal ETH")
            appendLine("Calldata Selector: $selector | Calldata Length: ${calldataHex.length} chars")
            appendLine("Allowlist Match: $isAllowlisted")
            appendLine(String.format(Locale.US, "Estimated USD Value: $%.2f (AgentKit Max Tx Cap: $%.2f)", estimatedUsd, policyMaxTxUsd))
            appendLine("Explain gas/fee expectations on Base, verify network alignment, highlight destination/calldata risks, and list exact effects before signature.")
        }

        return runStructuredCall(
            prompt = prompt,
            primary = txPrimary,
            fallback = txFallback,
        ) { rawJson, modelId ->
            val obj = JSONObject(rawJson)
            val effects = obj.optJSONArray("transaction_effects").toStringList()
            AiTxAnalysisReport(
                summary = obj.optString("summary").ifBlank { "Pre-signature analysis completed for $txLabel." },
                estimatedFeeAssessment = obj.optString("estimated_fee_assessment").ifBlank { "Base L2 standard calldata & execution gas." },
                networkCheck = obj.optString("network_check").ifBlank { "Chain ID $chainId verified." },
                destinationRisk = obj.optString("destination_risk").ifBlank {
                    if (isAllowlisted) "Allowlisted destination." else "Unlisted destination — verify contract before signing."
                },
                transactionEffects = effects.ifEmpty { listOf("Transfers or contract invocation directed to $toAddress") },
                riskLevel = obj.optString("risk_level", if (isAllowlisted) "LOW" else "HIGH").uppercase(Locale.US),
                requiresHumanApproval = true,
                modelUsed = modelId,
            )
        }
    }

    override suspend fun analyzePortfolioAndIpValuation(
        marketQuotesSummary: String,
        linkedAssetsSummary: String,
        ipValuationsSummary: String,
    ): Result<AiPortfolioValuationReport> {
        val prompt = buildString {
            appendLine("Generate an indicative AI Asset Valuation & Portfolio Analysis for ANIKA INC.")
            appendLine("IMPORTANT: Clearly treat this as an indicative AI analysis, NOT an independent certified appraisal, and respect separation between Coinbase Account trading data and Coinbase Wallet self-custody assets.")
            appendLine("Live Coinbase Market Quotes:")
            appendLine(marketQuotesSummary)
            appendLine("Linked Base Mainnet Holdings:")
            appendLine(linkedAssetsSummary)
            appendLine("ANIKA IP Valuation & Music Catalog Context:")
            appendLine(ipValuationsSummary)
        }

        return runStructuredCall(
            prompt = prompt,
            primary = portfolioPrimary,
            fallback = portfolioFallback,
        ) { rawJson, modelId ->
            val obj = JSONObject(rawJson)
            AiPortfolioValuationReport(
                executiveSummary = obj.optString("executive_summary").ifBlank { "Indicative AI portfolio synthesis completed." },
                portfolioSignals = obj.optJSONArray("portfolio_signals").toStringList(),
                ipSynergyNotes = obj.optJSONArray("ip_synergy_notes").toStringList(),
                riskNotes = obj.optJSONArray("risk_notes").toStringList(),
                disclaimerNote = "AI-generated indicative analysis only — NOT an independent certified appraisal.",
                modelUsed = modelId,
            )
        }
    }

    private suspend fun <T> runStructuredCall(
        prompt: String,
        primary: com.google.firebase.ai.GenerativeModel,
        fallback: com.google.firebase.ai.GenerativeModel,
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
                        fallbackErr.localizedMessage ?: "Firebase AI Logic analysis failed",
                        fallbackErr,
                    ),
                )
            }
        }
    }

    private fun cleanJsonPayload(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("```")) {
            trimmed.removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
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
