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

data class BusinessAiBriefResult(
    val title: String,
    val recommendation: String,
    val riskFlags: String,
    val nextAction: String,
    val modelUsed: String,
)

interface MuseBusinessAiClient {
    suspend fun generateExecutiveDecisionBrief(
        topic: String,
        factualLedgerContext: String,
    ): Result<BusinessAiBriefResult>
}

class FirebaseMuseBusinessAiClient : MuseBusinessAiClient {

    companion object {
        private const val TAG = "MuseBusinessAiClient"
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

    private val briefSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Short executive brief title"),
            "recommendation" to Schema.string("Actionable recommendation grounded strictly in the provided actuals vs estimates"),
            "riskFlags" to Schema.string("Explicit credential, regulatory, legal, or liquidity risks"),
            "nextAction" to Schema.string("Single next operator or owner-approved step"),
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
        block: suspend (GenerativeModel, String) -> T,
    ): T {
        val systemPrompt = "You are Meta Muse Enterprise Executive Advisor for ANIKA INC (Founder Leonard Garcia). " +
            "Never fabricate external filing confirmations, bank connections, or revenue. Clearly distinguish ACTUAL vs ESTIMATED vs PROJECTED."
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = briefSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content("system") { text(systemPrompt) },
        )
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary $PRIMARY_MODEL timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary $PRIMARY_MODEL transient error; failing over to $FALLBACK_MODEL", e)
        }
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = briefSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content("system") { text(systemPrompt) },
        )
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    override suspend fun generateExecutiveDecisionBrief(
        topic: String,
        factualLedgerContext: String,
    ): Result<BusinessAiBriefResult> {
        val prompt = """
            Topic: $topic
            Factual Enterprise Context (from ANIKA INC Room DB):
            $factualLedgerContext

            Produce a concise JSON brief distinguishing verified ACTUAL values, ESTIMATED taxes/projections, and blocked external credentials.
        """.trimIndent()

        return try {
            val (rawJson, modelUsed) = runWithFailover { model, modelId ->
                val text = model.generateContent(prompt).text?.trim()
                    ?: throw IllegalStateException("Empty response from Firebase AI.")
                text to modelId
            }
            val json = JSONObject(rawJson)
            Result.success(
                BusinessAiBriefResult(
                    title = json.optString("title", topic),
                    recommendation = json.optString("recommendation"),
                    riskFlags = json.optString("riskFlags"),
                    nextAction = json.optString("nextAction"),
                    modelUsed = modelUsed,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "generateExecutiveDecisionBrief failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Firebase AI executive brief failed.", e))
        }
    }
}
