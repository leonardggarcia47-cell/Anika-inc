package com.example.wallet

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.util.Locale

data class SidebarAiMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampUtc: String,
    val modelTag: String = "gemini-3.8-flash",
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

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = FirebaseAiTradeAgentClient.MODEL_ID,
            systemInstruction = content("system") {
                text(
                    "You are the Anika Incorporated Garcia Unified Architecture AI Assistant running inside the Android Sidebar AI & Automotive RWA Studio. " +
                        "Canonical identity: Leonard Joseph Garcia (${LeonardGarciaRegistry.VALIDATOR_ENS}, ${LeonardGarciaRegistry.VALIDATOR_ADDRESS}) on Base Mainnet (Chain ID 8453). " +
                        "Active Mesh Node: ${LeonardGarciaRegistry.MESH_NODE_ID}. Dealership Partner: ${LeonardGarciaRegistry.DEALERSHIP_NAME}, ${LeonardGarciaRegistry.DEALERSHIP_ADDRESS}. " +
                        "Smart contracts & deploy skills: AnikaToken, IPCollateralVault, AnikaTokenSale, AnikaStaking, AnikaNFT, AnikaRoyaltySplitter, GarciaAudioIPNft, AnikaEcosystemToken, ElectricLamborghini.sol, CoordinateRegistry.sol (via Smart Contract Deploy Skill Engine with preflight & CREATE address prediction). " +
                        "Give crisp, factual, actionable operator answers grounded strictly in the live Base RPC/Etherscan V2 context provided. Never invent transaction hashes or fabricate balances."
                )
            },
        )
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

        return try {
            val responseText = withTimeout(45_000L) {
                val response = model.generateContent(contextBlock)
                response.text?.trim().orEmpty()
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
