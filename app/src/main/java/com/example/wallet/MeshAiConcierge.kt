package com.example.wallet

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.util.Locale

private const val MESH_AI_TAG = "MeshAiConcierge"
private const val MESH_PRIMARY_TIMEOUT_MS = 25_000L
private const val MESH_FALLBACK_TIMEOUT_MS = 35_000L

data class SidebarAiMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampUtc: String,
    val modelTag: String = "gemini-4-hydrogen",
)

interface MeshAiConciergeClient {
    suspend fun askConcierge(
        userPrompt: String,
        meshTelemetry: BaseMeshTelemetry,
        linkedWalletAddress: String?,
        tokenSnapshots: List<TokenBalanceSnapshot>,
        selectedVehicle: BellevueLamborghiniVehicle?,
    ): Result<String>
}

class FirebaseMeshAiConciergeClient : MeshAiConciergeClient {

    private val systemPrompt = content("system") {
        text(
            "You are the Anika Incorporated Garcia Unified Architecture AI Assistant running inside the Android Sidebar AI & Automotive RWA Studio. " +
                "Canonical identity: Leonard Joseph Garcia (${LeonardGarciaRegistry.VALIDATOR_ENS}, ${LeonardGarciaRegistry.VALIDATOR_ADDRESS}) on Base Mainnet (Chain ID 8453). " +
                "Active Mesh Node: ${LeonardGarciaRegistry.MESH_NODE_ID}. Dealership Partner: ${LeonardGarciaRegistry.DEALERSHIP_NAME}, ${LeonardGarciaRegistry.DEALERSHIP_ADDRESS}. " +
                "Smart contracts & deploy skills: AnikaToken, IPCollateralVault, AnikaTokenSale, AnikaStaking, AnikaNFT, AnikaRoyaltySplitter, GarciaAudioIPNft, AnikaEcosystemToken, ElectricLamborghini.sol, CoordinateRegistry.sol (via Smart Contract Deploy Skill Engine with preflight & CREATE address prediction). " +
                "Give crisp, factual, actionable operator answers grounded strictly in the live Base RPC/Etherscan V2 context provided. Never invent transaction hashes or fabricate balances."
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private val primaryModel by lazy { buildModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackModel by lazy { buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val m = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in m || Regex("\\b(?:400|401|403)\\b").containsMatchIn(m)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(m) ||
                listOf("unavailable", "overloaded", "high demand", "quota", "rate limit", "resource exhausted").any { it in m }
        }
        return false
    }

    override suspend fun askConcierge(
        userPrompt: String,
        meshTelemetry: BaseMeshTelemetry,
        linkedWalletAddress: String?,
        tokenSnapshots: List<TokenBalanceSnapshot>,
        selectedVehicle: BellevueLamborghiniVehicle?,
    ): Result<String> {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a prompt for Sidebar AI."))
        }

        val contextBlock = buildString {
            appendLine("=== LIVE BASE MAINNET MESH CONTEXT ===")
            appendLine("Node ID: ${meshTelemetry.nodeId}")
            appendLine("Base Block: #${meshTelemetry.blockNumber}")
            appendLine("Base Gas: ${String.format(Locale.US, "%.4f Gwei", meshTelemetry.gasGwei)}")
            appendLine("ETH/USD Spot: $${String.format(Locale.US, "%,.2f", meshTelemetry.ethUsdPrice)}")
            appendLine("Connected Wallet: ${linkedWalletAddress ?: "Read-Only (${LeonardGarciaRegistry.VALIDATOR_ADDRESS})"}")
            if (tokenSnapshots.isNotEmpty()) {
                appendLine("Token Balances:")
                tokenSnapshots.forEach { t ->
                    appendLine("- ${t.spec.symbol} (${t.spec.contractAddress}): ${t.formattedBalance}")
                }
            }
            if (selectedVehicle != null) {
                val eqEth = LeonardGarciaRegistry.ethEquivalent(selectedVehicle.msrpUsd, meshTelemetry.ethUsdPrice)
                appendLine("Selected Bellevue Lamborghini: ${selectedVehicle.displayTitle} [${selectedVehicle.stockTag}]")
                appendLine("MSRP: $${String.format(Locale.US, "%,d", selectedVehicle.msrpUsd)} (~${String.format(Locale.US, "%.2f", eqEth)} ETH)")
                appendLine("Spec: ${selectedVehicle.powertrain} | ${selectedVehicle.exteriorSpec}")
            }
            appendLine("=== USER REQUEST ===")
            append(cleanPrompt)
        }

        suspend fun streamFrom(model: GenerativeModel): String {
            val sb = StringBuilder()
            model.generateContentStream(contextBlock).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            return sb.toString().trim()
        }

        return try {
            val responseText = try {
                withTimeout(MESH_PRIMARY_TIMEOUT_MS) { streamFrom(primaryModel) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(MESH_AI_TAG, "Primary timed out; falling back to gemini-3.5-flash-lite", e)
                withTimeout(MESH_FALLBACK_TIMEOUT_MS) { streamFrom(fallbackModel) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransient(e)) throw e
                Log.w(MESH_AI_TAG, "Primary transient failure; falling back to gemini-3.5-flash-lite", e)
                withTimeout(MESH_FALLBACK_TIMEOUT_MS) { streamFrom(fallbackModel) }
            }
            if (responseText.isBlank()) {
                Result.failure(IllegalStateException("Gemini AI returned an empty response."))
            } else {
                Result.success(responseText)
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Gemini AI request timed out.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Firebase AI Logic request failed.", e))
        }
    }
}
