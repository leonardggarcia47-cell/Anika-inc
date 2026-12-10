package com.example.nexus

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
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
import org.json.JSONObject
import java.util.Locale

data class AiGeneratedCodeArtifact(
    val relativePath: String,
    val language: String,
    val moduleCategory: String,
    val codeContent: String,
    val architectureNotes: String,
    val modelUsed: String,
)

data class AiGeneratedContractSpec(
    val contractName: String,
    val symbolOrTag: String,
    val soliditySource: String,
    val interfaceSource: String,
    val deployScriptSource: String,
    val upgradePlanSource: String,
    val testSuiteSource: String,
    val securityNotes: String,
    val modelUsed: String,
)

data class AiDesignedDeveloperTool(
    val toolId: String,
    val displayName: String,
    val description: String,
    val interfaceSignature: String,
    val implementationSource: String,
    val inputSchemaJson: String,
    val outputSchemaJson: String,
    val permissionTier: String,
    val modelUsed: String,
)

interface AiDevAiClient {
    suspend fun generateCodeArtifact(
        kind: String,
        specification: String,
        existingContextSummary: String,
    ): Result<AiGeneratedCodeArtifact>

    suspend fun generateSmartContractSpec(
        contractType: String,
        contractName: String,
        objective: String,
        existingContractsSummary: String,
    ): Result<AiGeneratedContractSpec>

    suspend fun designCustomDeveloperTool(
        objective: String,
        existingToolIdsCsv: String,
    ): Result<AiDesignedDeveloperTool>
}

class FirebaseAiDevAiClient : AiDevAiClient {

    companion object {
        private const val TAG = "AiDevAiClient"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
        )
    }

    private val codeSchema = Schema.obj(
        properties = mapOf(
            "relativePath" to Schema.string("Relative path inside sandbox/, e.g. sandbox/feature/MyModule.kt"),
            "language" to Schema.string("KOTLIN, SOLIDITY, JSON, SQL, or MARKDOWN"),
            "moduleCategory" to Schema.string("SANDBOX_KOTLIN, API_SCHEMA, MIGRATION, TEST_SUITE, DEPLOY_CONFIG, or DOCUMENTATION"),
            "codeContent" to Schema.string("Complete compiling code or specification without placeholders"),
            "architectureNotes" to Schema.string("Concise notes on dependencies, Play compliance, and test coverage"),
        ),
    )

    private val contractSchema = Schema.obj(
        properties = mapOf(
            "contractName" to Schema.string("Valid PascalCase Solidity contract name"),
            "symbolOrTag" to Schema.string("Uppercase short tag or token symbol"),
            "soliditySource" to Schema.string("Complete Solidity ^0.8.24 contract with CEI, owner pin, and events"),
            "interfaceSource" to Schema.string("Solidity interface IContractName"),
            "deployScriptSource" to Schema.string("Foundry/Hardhat deployment script for Base Mainnet 8453"),
            "upgradePlanSource" to Schema.string("Upgrade, governance, and storage layout safety plan"),
            "testSuiteSource" to Schema.string("Foundry Solidity test suite covering happy paths, access control, and fuzz bounds"),
            "securityNotes" to Schema.string("Reentrancy, access control, and gas analysis notes"),
        ),
    )

    private val toolSchema = Schema.obj(
        properties = mapOf(
            "toolId" to Schema.string("Unique snake_case tool identifier starting with ai_custom_"),
            "displayName" to Schema.string("Short human-readable tool title"),
            "description" to Schema.string("Clear description of what the developer tool validates or produces"),
            "interfaceSignature" to Schema.string("Kotlin suspend interface method signature"),
            "implementationSource" to Schema.string("Concrete Kotlin implementation logic for the developer tool"),
            "inputSchemaJson" to Schema.string("JSON Schema string describing accepted parameters"),
            "outputSchemaJson" to Schema.string("JSON Schema string describing returned payload"),
            "permissionTier" to Schema.enumeration(
                values = listOf("SANDBOX_AUTONOMOUS", "PROJECT_READ_ONLY", "OWNER_WALLET_GATED"),
                description = "Strict privilege tier for execution.",
            ),
        ),
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFailover(
        schema: Schema,
        systemText: String,
        block: suspend (GenerativeModel, String) -> T,
    ): T {
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content("system") { text(systemText) },
        )
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(primary, PRIMARY_MODEL)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary $PRIMARY_MODEL timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary $PRIMARY_MODEL transient failure; failing over to $FALLBACK_MODEL", e)
        }
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content("system") { text(systemText) },
        )
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(fallback, FALLBACK_MODEL)
        }
    }

    override suspend fun generateCodeArtifact(
        kind: String,
        specification: String,
        existingContextSummary: String,
    ): Result<AiGeneratedCodeArtifact> {
        val prompt = """
            Artifact Kind: $kind
            Specification: $specification
            Existing Project & Sandbox Context:
            $existingContextSummary

            Rules:
            - Never hardcode API keys or secrets.
            - Target Android Kotlin / Jetpack Compose M3 or Base Mainnet (Chain ID 8453).
            - Keep IP assets unlocked (no auto-lock rules).
            - Return complete code inside codeContent.
        """.trimIndent()

        return try {
            val (rawJson, modelId) = runWithFailover(
                schema = codeSchema,
                systemText = "You are ANIKA ARCHITECT & GEMINI engineering system for Anika Incorporated. Produce complete, verifiable, Play-compliant code artifacts.",
            ) { model, id ->
                val text = model.generateContent(prompt).text?.trim()
                    ?: throw IllegalStateException("Empty response from Firebase AI.")
                text to id
            }
            val json = JSONObject(rawJson)
            Result.success(
                AiGeneratedCodeArtifact(
                    relativePath = json.optString("relativePath", "sandbox/GeneratedArtifact.kt"),
                    language = json.optString("language", "KOTLIN"),
                    moduleCategory = json.optString("moduleCategory", "SANDBOX_KOTLIN"),
                    codeContent = json.optString("codeContent"),
                    architectureNotes = json.optString("architectureNotes"),
                    modelUsed = modelId,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generateCodeArtifact failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Firebase AI code generation failed.", e))
        }
    }

    override suspend fun generateSmartContractSpec(
        contractType: String,
        contractName: String,
        objective: String,
        existingContractsSummary: String,
    ): Result<AiGeneratedContractSpec> {
        val prompt = """
            Contract Type: $contractType
            Preferred Name: $contractName
            Objective: $objective
            Existing Base Mainnet (8453) Contracts Already Deployed (inspect first, do not duplicate):
            $existingContractsSummary

            Security invariants:
            - Solc ^0.8.24, zero delegatecall/selfdestruct/tx.origin auth, Checks-Effects-Interactions, explicit events.
            - Pin owner/treasury to 0x2E85106E70B556bc88dd36131A2650b1bd81dF16 (leonardg.base.eth).
            - Provide contract, interface, Base 8453 deploy script, upgrade plan, and Foundry test suite.
        """.trimIndent()

        return try {
            val (rawJson, modelId) = runWithFailover(
                schema = contractSchema,
                systemText = "You are ANIKA ARCHITECT Smart Contract Factory on Base Mainnet 8453. Generate secure, auditable Solidity 0.8.24 bundles.",
            ) { model, id ->
                val text = model.generateContent(prompt).text?.trim()
                    ?: throw IllegalStateException("Empty contract spec response from Firebase AI.")
                text to id
            }
            val json = JSONObject(rawJson)
            Result.success(
                AiGeneratedContractSpec(
                    contractName = json.optString("contractName", contractName),
                    symbolOrTag = json.optString("symbolOrTag", "ANIKA"),
                    soliditySource = json.optString("soliditySource"),
                    interfaceSource = json.optString("interfaceSource"),
                    deployScriptSource = json.optString("deployScriptSource"),
                    upgradePlanSource = json.optString("upgradePlanSource"),
                    testSuiteSource = json.optString("testSuiteSource"),
                    securityNotes = json.optString("securityNotes"),
                    modelUsed = modelId,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generateSmartContractSpec failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Firebase AI contract generation failed.", e))
        }
    }

    override suspend fun designCustomDeveloperTool(
        objective: String,
        existingToolIdsCsv: String,
    ): Result<AiDesignedDeveloperTool> {
        val prompt = """
            New Tool Objective: $objective
            Existing Registered Tool IDs (MUST NOT DUPLICATE):
            $existingToolIdsCsv

            Design a distinct, reusable developer engineering tool with strict JSON schemas and privilege tier.
        """.trimIndent()

        return try {
            val (rawJson, modelId) = runWithFailover(
                schema = toolSchema,
                systemText = "You are ANIKA DEVELOPER TOOL FACTORY. Build non-duplicate developer tools with typed JSON schemas and strict security review metadata.",
            ) { model, id ->
                val text = model.generateContent(prompt).text?.trim()
                    ?: throw IllegalStateException("Empty tool design response from Firebase AI.")
                text to id
            }
            val json = JSONObject(rawJson)
            Result.success(
                AiDesignedDeveloperTool(
                    toolId = json.optString("toolId", "ai_custom_tool"),
                    displayName = json.optString("displayName", "Custom Dev Tool"),
                    description = json.optString("description"),
                    interfaceSignature = json.optString("interfaceSignature"),
                    implementationSource = json.optString("implementationSource"),
                    inputSchemaJson = json.optString("inputSchemaJson", "{}"),
                    outputSchemaJson = json.optString("outputSchemaJson", "{}"),
                    permissionTier = json.optString("permissionTier", "SANDBOX_AUTONOMOUS"),
                    modelUsed = modelId,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "designCustomDeveloperTool failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Firebase AI developer tool synthesis failed.", e))
        }
    }
}
