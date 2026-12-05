package com.example.bridge

import com.example.wallet.GoogleWeeklySettlementEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class TrackReleaseAuditResult(
    val trackTitle: String,
    val frequencyHz: Int,
    val bpm: Int,
    val vocalArrangementCheck: String,
    val dspMetadataChecklist: List<String>,
    val socialHookLine: String,
    val releaseReadyScore: Int,
    val modelUsed: String,
    val auditedAtUtc: String,
)

interface SunoCatalogAuditClient {
    suspend fun auditTrackForRelease(
        trackTitle: String,
        lyricsOrNotes: String,
        frequencyHz: Int = 432,
        bpm: Int = 92,
    ): Result<TrackReleaseAuditResult>
}

class SunoCatalogAuditTool : SunoCatalogAuditClient {
    private val auditSchema = Schema.obj(
        properties = mapOf(
            "vocalArrangementCheck" to Schema.string(
                description = "Verification of deep male lead vocals and high-register female vocals (Nevaeh rap verses, Sara hooks)",
            ),
            "dspMetadataChecklist" to Schema.array(
                items = Schema.string(),
                description = "Concrete RouteNote/JumpStr/Spotify release readiness items",
            ),
            "socialHookLine" to Schema.string(
                description = "High-retention 3-second hook for Instagram @anika_inc_ and Facebook Reels",
            ),
            "releaseReadyScore" to Schema.integer(
                description = "Score from 0 to 100 for commercial DSP and video readiness",
            ),
        ),
    )

    private fun modelFor(name: String, level: ThinkingLevel) = Firebase.ai.generativeModel(
        modelName = name,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = auditSchema
            maxOutputTokens = 2048
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

    override suspend fun auditTrackForRelease(
        trackTitle: String,
        lyricsOrNotes: String,
        frequencyHz: Int,
        bpm: Int,
    ): Result<TrackReleaseAuditResult> {
        val cleanTitle = trackTitle.trim().ifBlank { "feazer burn" }
        val prompt = """
            Audit this Anika Incorporated (@anikainc) track for commercial release via JumpStr/RouteNote and 9:16 Reels:
            Title: "$cleanTitle"
            Tuning: $frequencyHz Hz | Tempo: $bpm BPM
            Notes/Lyrics: "$lyricsOrNotes"
            Enforce Anika Inc audio standards:
            - Deep male lead vocal register for Leonard Garcia
            - High-register female vocals for Nevaeh (rap verses) and Sara (melodic hooks)
            - Zero synthetic distortion, 432/528 Hz harmonic alignment.
            Respond strictly matching the JSON schema.
        """.trimIndent()

        return try {
            val (rawJson, modelId) = try {
                withTimeout(25_000L) {
                    val resp = modelFor("gemini-4-hydrogen", ThinkingLevel.LOW).generateContent(prompt)
                    (resp.text.orEmpty()) to "gemini-4-hydrogen"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                withTimeout(35_000L) {
                    val resp = modelFor("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL).generateContent(prompt)
                    (resp.text.orEmpty()) to "gemini-3.5-flash-lite"
                }
            }

            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty Suno audit payload."))
            }

            val json = JSONObject(rawJson)
            val arr = json.optJSONArray("dspMetadataChecklist")
            val checklist = if (arr == null) {
                emptyList()
            } else {
                List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
            }

            Result.success(
                TrackReleaseAuditResult(
                    trackTitle = cleanTitle,
                    frequencyHz = frequencyHz,
                    bpm = bpm,
                    vocalArrangementCheck = json.optString("vocalArrangementCheck"),
                    dspMetadataChecklist = checklist,
                    socialHookLine = json.optString("socialHookLine"),
                    releaseReadyScore = json.optInt("releaseReadyScore", 90).coerceIn(0, 100),
                    modelUsed = modelId,
                    auditedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
