package com.example.musev6.social

import android.util.Log
import com.example.data.model.AnimatedVisualWorld
import com.example.data.model.CampaignEntity
import com.example.data.model.ContentAssetEntity
import com.example.data.model.ContentDraftEntity
import com.example.data.model.SocialAccountEntity
import com.example.data.model.VisualWorldsUiState
import com.example.wallet.GoogleWeeklySettlementEngine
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
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

private const val CONTENT_AI_TAG = "MuseContentGen"

enum class BrandCampaignTemplate(
    val code: String,
    val displayName: String,
    val voiceSummary: String,
    val defaultHashtags: String,
) {
    LEONARD_GARCIA(
        code = "LEONARD_GARCIA",
        displayName = "Leonard Garcia",
        voiceSummary = "Founder & artist direct storytelling — authentic studio sessions, live stems, Base 8453 ownership.",
        defaultHashtags = "#LeonardGarcia #AnikaInc #IndependentArtist #432Hz",
    ),
    GARCIA_SOUND(
        code = "GARCIA_SOUND",
        displayName = "GarciaSound",
        voiceSummary = "Sonic engineering & 432/528 Hz Solfeggio production — stem breakdowns, vocals, and lossless WAV craft.",
        defaultHashtags = "#GarciaSound #432Hz #528Hz #StudioMasters #Solfeggio",
    ),
    ZEPLIN_RECORDS(
        code = "ZEPLIN_RECORDS",
        displayName = "Zeplin Records",
        voiceSummary = "Label release rollouts, DSP pre-saves, music poster drops, and multi-platform music video syndication.",
        defaultHashtags = "#ZeplinRecords #NewMusicRelease #MusicVideo #DSP",
    ),
    ANIKA_INC(
        code = "ANIKA_INC",
        displayName = "Anika Inc",
        voiceSummary = "Unified media, animated Visual Worlds, AI music tech, and creator economy flagship announcements.",
        defaultHashtags = "#AnikaInc #MetaMuse #VisualWorlds #GarciaSounds",
    ),
}

data class GeneratedPlatformVariation(
    val platform: SocialPlatform,
    val title: String,
    val hookLine: String,
    val caption: String,
    val hashtags: String,
    val callToAction: String,
    val mediaAdaptationNote: String,
    val modelUsed: String,
)

data class VideoDistributionSpec(
    val assetId: String,
    val assetTitle: String,
    val songTitle: String,
    val platform: SocialPlatform,
    val targetFormatLabel: String,
    val aspectRatio: String,
    val maxDurationSec: Int,
    val targetResolution: String,
    val audioMasterSpec: String,
    val isMediaValidated: Boolean,
    val validationNote: String,
)

interface SocialContentAiClient {
    suspend fun generatePostVariations(
        brand: BrandCampaignTemplate,
        songTitle: String,
        topicOrNotes: String,
        targetPlatforms: List<SocialPlatform>,
    ): Result<List<GeneratedPlatformVariation>>

    suspend fun generateHashtagCluster(
        brand: BrandCampaignTemplate,
        songTitle: String,
        platform: SocialPlatform,
    ): Result<List<String>>
}

class FirebaseSocialContentAiClient : SocialContentAiClient {

    private val variationSchema = Schema.obj(
        properties = mapOf(
            "variations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "platform" to Schema.string(description = "One of FACEBOOK, INSTAGRAM, TIKTOK, YOUTUBE, TELEGRAM, THREADS"),
                        "title" to Schema.string(description = "Punchy post or Short title"),
                        "hookLine" to Schema.string(description = "3-second scroll-stopper opening line"),
                        "caption" to Schema.string(description = "Platform-tailored post body without generic AI filler"),
                        "hashtags" to Schema.string(description = "Targeted discovery hashtags space-separated"),
                        "callToAction" to Schema.string(description = "Specific CTA e.g. Stream feazer burn on Suno @anikainc"),
                    ),
                ),
            ),
        ),
    )

    private val hashtagSchema = Schema.obj(
        properties = mapOf(
            "hashtags" to Schema.array(items = Schema.string(), description = "6 to 10 high-intent hashtags starting with #"),
        ),
    )

    private fun modelFor(name: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    override suspend fun generatePostVariations(
        brand: BrandCampaignTemplate,
        songTitle: String,
        topicOrNotes: String,
        targetPlatforms: List<SocialPlatform>,
    ): Result<List<GeneratedPlatformVariation>> {
        val platformList = targetPlatforms.ifEmpty { listOf(SocialPlatform.FACEBOOK, SocialPlatform.INSTAGRAM) }
        val prompt = """
            You are Muse Content Creator for ${brand.displayName}.
            Brand Voice: ${brand.voiceSummary}
            Featured Track / Release: "$songTitle"
            Campaign Context: "$topicOrNotes"
            Target Platforms: ${platformList.joinToString { it.code }}

            Generate one platform-native variation for EACH requested platform.
            Include punchy 3-second hookLine, specific caption, targeted hashtags, and clear callToAction.
            Return JSON matching the schema.
        """.trimIndent()

        return try {
            val (raw, modelId) = runFailover(prompt, variationSchema)
            val root = JSONObject(raw)
            val arr = root.optJSONArray("variations") ?: JSONArray()
            val out = mutableListOf<GeneratedPlatformVariation>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val plat = SocialPlatform.fromCode(item.optString("platform"))
                val spec = MuseVideoDistribution.adaptSpecForPlatform(
                    assetTitle = songTitle,
                    songTitle = songTitle,
                    assetId = "asset_ai",
                    mediaUrl = "",
                    durationSec = 45,
                    platform = plat,
                )
                out += GeneratedPlatformVariation(
                    platform = plat,
                    title = item.optString("title", "${brand.displayName} — $songTitle"),
                    hookLine = item.optString("hookLine"),
                    caption = item.optString("caption"),
                    hashtags = item.optString("hashtags", brand.defaultHashtags),
                    callToAction = item.optString("callToAction"),
                    mediaAdaptationNote = "${spec.targetFormatLabel} (${spec.aspectRatio} • ${spec.targetResolution})",
                    modelUsed = modelId,
                )
            }
            if (out.isEmpty()) {
                Result.failure(IllegalStateException("Gemini returned zero social variations."))
            } else {
                Result.success(out)
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Log.e(CONTENT_AI_TAG, "generatePostVariations failed", e)
            Result.failure(e)
        }
    }

    override suspend fun generateHashtagCluster(
        brand: BrandCampaignTemplate,
        songTitle: String,
        platform: SocialPlatform,
    ): Result<List<String>> {
        val prompt = """
            You are Muse Hashtag Intelligence for ${brand.displayName}.
            Generate 8 high-signal, non-spammy hashtags for "${platform.displayName}" promoting track "$songTitle".
            Return JSON strictly matching the schema.
        """.trimIndent()
        return try {
            val (raw, _) = runFailover(prompt, hashtagSchema)
            val arr = JSONObject(raw).optJSONArray("hashtags") ?: JSONArray()
            val list = List(arr.length()) { i -> arr.optString(i).trim() }
                .filter { it.isNotBlank() }
                .map { if (it.startsWith("#")) it else "#$it" }
            Result.success(list)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun runFailover(prompt: String, schema: Schema): Pair<String, String> {
        return try {
            withTimeout(25_000L) {
                val resp = modelFor("gemini-4-hydrogen", ThinkingLevel.LOW, schema).generateContent(prompt)
                val text = resp.text.orEmpty().cleanJsonFence()
                require(text.isNotBlank()) { "Empty response from gemini-4-hydrogen" }
                text to "gemini-4-hydrogen"
            }
        } catch (c: CancellationException) {
            throw c
        } catch (_: Exception) {
            withTimeout(35_000L) {
                val resp = modelFor("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema).generateContent(prompt)
                val text = resp.text.orEmpty().cleanJsonFence()
                require(text.isNotBlank()) { "Empty response from gemini-3.5-flash-lite" }
                text to "gemini-3.5-flash-lite"
            }
        }
    }

    private fun String.cleanJsonFence(): String =
        trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
}

object MuseVideoDistribution {
    fun adaptSpecForPlatform(
        assetId: String,
        assetTitle: String,
        songTitle: String,
        mediaUrl: String,
        durationSec: Int,
        platform: SocialPlatform,
    ): VideoDistributionSpec {
        val cleanUrl = mediaUrl.trim()
        return when (platform) {
            SocialPlatform.INSTAGRAM -> VideoDistributionSpec(
                assetId = assetId,
                assetTitle = assetTitle,
                songTitle = songTitle,
                platform = platform,
                targetFormatLabel = "Instagram Reels (9:16)",
                aspectRatio = "9:16",
                maxDurationSec = 90,
                targetResolution = "1080x1920",
                audioMasterSpec = "48 kHz / 24-bit WAV normalized -14 LUFS",
                isMediaValidated = cleanUrl.startsWith("https://") && durationSec <= 90,
                validationNote = when {
                    !cleanUrl.startsWith("https://") -> "Needs public HTTPS media URL for IG Graph API upload"
                    durationSec > 90 -> "Trim clip to <= 90s for Reels eligibility"
                    else -> "Validated for IG Reels 9:16 container"
                },
            )
            SocialPlatform.TIKTOK -> VideoDistributionSpec(
                assetId = assetId,
                assetTitle = assetTitle,
                songTitle = songTitle,
                platform = platform,
                targetFormatLabel = "TikTok Vertical Video",
                aspectRatio = "9:16",
                maxDurationSec = 180,
                targetResolution = "1080x1920",
                audioMasterSpec = "44.1/48 kHz stereo PCM AAC export",
                isMediaValidated = cleanUrl.startsWith("https://"),
                validationNote = if (cleanUrl.startsWith("https://")) "Validated for TikTok PULL_FROM_URL" else "Requires public HTTPS video URL",
            )
            SocialPlatform.YOUTUBE -> VideoDistributionSpec(
                assetId = assetId,
                assetTitle = assetTitle,
                songTitle = songTitle,
                platform = platform,
                targetFormatLabel = if (durationSec in 1..60) "YouTube Shorts (<=60s)" else "YouTube Standard Video (16:9)",
                aspectRatio = if (durationSec in 1..60) "9:16" else "16:9",
                maxDurationSec = if (durationSec in 1..60) 60 else 900,
                targetResolution = if (durationSec in 1..60) "1080x1920" else "1920x1080",
                audioMasterSpec = "48 kHz / 24-bit lossless WAV master",
                isMediaValidated = true,
                validationNote = "Metadata ready; Shorts tag auto-applied when duration <= 60s",
            )
            SocialPlatform.FACEBOOK -> VideoDistributionSpec(
                assetId = assetId,
                assetTitle = assetTitle,
                songTitle = songTitle,
                platform = platform,
                targetFormatLabel = "Facebook Page Reel / Link Post",
                aspectRatio = "9:16",
                maxDurationSec = 90,
                targetResolution = "1080x1920",
                audioMasterSpec = "48 kHz / 16-bit WAV -> AAC",
                isMediaValidated = true,
                validationNote = "Supports both Page feed posts and linked Reel assets",
            )
            SocialPlatform.TELEGRAM -> VideoDistributionSpec(
                assetId = assetId,
                assetTitle = assetTitle,
                songTitle = songTitle,
                platform = platform,
                targetFormatLabel = "Telegram Channel Drop",
                aspectRatio = "16:9 or 9:16",
                maxDurationSec = 600,
                targetResolution = "1080p MP4 / Audio preview",
                audioMasterSpec = "432/528 Hz lossless preview + link",
                isMediaValidated = true,
                validationNote = "Ready for instant Telegram Bot channel broadcast",
            )
            SocialPlatform.THREADS -> VideoDistributionSpec(
                assetId = assetId,
                assetTitle = assetTitle,
                songTitle = songTitle,
                platform = platform,
                targetFormatLabel = "Threads Text + Release Card",
                aspectRatio = "Text <=500 chars / 9:16 attach",
                maxDurationSec = 300,
                targetResolution = "1080x1920",
                audioMasterSpec = "Companion Suno/Spotify URL embed",
                isMediaValidated = true,
                validationNote = "Validated for Threads v1.0 container publish",
            )
        }
    }
}

object MuseCampaignManager {
    fun computeContentHash(platform: String, title: String, caption: String): String {
        val normalized = "${platform.uppercase(Locale.US)}|${title.trim().lowercase(Locale.US)}|${caption.trim().lowercase(Locale.US).replace(Regex("\\s+"), " ")}"
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    fun defaultAccountsSeed(): List<SocialAccountEntity> {
        val nowMs = System.currentTimeMillis()
        return SocialPlatform.entries.map { plat ->
            val defaultHandle = when (plat) {
                SocialPlatform.FACEBOOK -> "Anika Inc Page"
                SocialPlatform.INSTAGRAM -> "@anika_inc_"
                SocialPlatform.TIKTOK -> "@anikainc_official"
                SocialPlatform.YOUTUBE -> "@leonardgarcia-l6r"
                SocialPlatform.TELEGRAM -> "@anikainc_channel"
                SocialPlatform.THREADS -> "@leonardggarcia"
            }
            SocialAccountEntity(
                id = "acct_${plat.code.lowercase(Locale.US)}",
                platform = plat.code,
                handle = defaultHandle,
                displayName = plat.displayName,
                accountIdentifier = "",
                connectionStatus = "UNCONNECTED",
                supportedCapabilitiesCsv = plat.supportedCapabilities.joinToString(","),
                unsupportedNotes = plat.documentedLimitations,
                credentialRefId = null,
                lastVerifiedAtUtc = null,
                updatedAtEpochMs = nowMs,
            )
        }
    }

    fun defaultAssetsSeed(): List<ContentAssetEntity> {
        val nowMs = System.currentTimeMillis()
        val worlds: List<AnimatedVisualWorld> = VisualWorldsUiState.defaultVisualWorlds()
        val firstWorld = worlds.firstOrNull()
        val secondWorld = worlds.getOrNull(1)
        return listOf(
            ContentAssetEntity(
                id = "asset_feazer_burn",
                title = "feazer burn — Master WAV & Visualizer Reel",
                assetType = "REEL",
                songTitle = "feazer burn",
                frequencyHz = 432,
                bpm = 92,
                visualWorldId = firstWorld?.id,
                mediaUrlOrPath = firstWorld?.firebaseStorageUrl.orEmpty(),
                aspectRatio = "9:16",
                durationSec = 45,
                targetPlatformsCsv = "INSTAGRAM,TIKTOK,FACEBOOK,YOUTUBE,TELEGRAM,THREADS",
                notes = "Lead GarciaSound 432 Hz single; lossless RIFF/WAV + Citadel visual loop",
                createdAtEpochMs = nowMs,
            ),
            ContentAssetEntity(
                id = "asset_one_time",
                title = "one time — Master Music Poster & Short",
                assetType = "SHORT",
                songTitle = "one time",
                frequencyHz = 528,
                bpm = 92,
                visualWorldId = secondWorld?.id,
                mediaUrlOrPath = secondWorld?.firebaseStorageUrl.orEmpty(),
                aspectRatio = "9:16",
                durationSec = 38,
                targetPlatformsCsv = "INSTAGRAM,TIKTOK,YOUTUBE,FACEBOOK",
                notes = "Zeplin Records / Anika Inc 528 Hz feature drop",
                createdAtEpochMs = nowMs - 1000L,
            ),
            ContentAssetEntity(
                id = "asset_bl_w_job",
                title = "bl w job — Viral Studio Session Reel",
                assetType = "VIDEO",
                songTitle = "bl w job",
                frequencyHz = 432,
                bpm = 92,
                visualWorldId = worlds.getOrNull(2)?.id,
                mediaUrlOrPath = worlds.getOrNull(2)?.firebaseStorageUrl.orEmpty(),
                aspectRatio = "9:16",
                durationSec = 52,
                targetPlatformsCsv = "INSTAGRAM,FACEBOOK,TIKTOK,YOUTUBE,THREADS,TELEGRAM",
                notes = "Top-performing Anika Inc organic Reel cut (10.8K+ historical proof)",
                createdAtEpochMs = nowMs - 2000L,
            ),
            ContentAssetEntity(
                id = "asset_stupid",
                title = "stupid — 432 Hz Studio WAV Cut",
                assetType = "REEL",
                songTitle = "stupid",
                frequencyHz = 432,
                bpm = 92,
                visualWorldId = worlds.getOrNull(3)?.id,
                mediaUrlOrPath = worlds.getOrNull(3)?.firebaseStorageUrl.orEmpty(),
                aspectRatio = "9:16",
                durationSec = 35,
                targetPlatformsCsv = "INSTAGRAM,TIKTOK,FACEBOOK,THREADS",
                notes = "High-energy 92 BPM reel asset from Sound Lab",
                createdAtEpochMs = nowMs - 3000L,
            ),
            ContentAssetEntity(
                id = "asset_monolith",
                title = "MONOLITH — Full Cinematic Visualizer",
                assetType = "VIDEO",
                songTitle = "MONOLITH",
                frequencyHz = 963,
                bpm = 92,
                visualWorldId = worlds.getOrNull(5)?.id,
                mediaUrlOrPath = worlds.getOrNull(5)?.firebaseStorageUrl.orEmpty(),
                aspectRatio = "16:9",
                durationSec = 180,
                targetPlatformsCsv = "YOUTUBE,FACEBOOK,TELEGRAM",
                notes = "Full-length YouTube + Telegram release film with 963 Hz Crown Gate art",
                createdAtEpochMs = nowMs - 4000L,
            ),
        )
    }

    fun defaultCampaignTemplatesSeed(): List<CampaignEntity> {
        val nowMs = System.currentTimeMillis()
        val utc = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        return listOf(
            CampaignEntity(
                id = "camp_leonard_garcia",
                name = "Leonard Garcia — Direct Artist & Founder Drops",
                brandTemplate = BrandCampaignTemplate.LEONARD_GARCIA.code,
                objective = "Grow direct listener relationships for 'bl w job' and behind-the-scenes 432 Hz engineering",
                targetSongTitle = "bl w job",
                targetVideoAssetId = "asset_bl_w_job",
                targetPlatformsCsv = "FACEBOOK,INSTAGRAM,THREADS,TELEGRAM",
                dailyScheduleRule = "DAILY",
                status = "ACTIVE",
                adSpendApproved = false,
                budgetLimitUsd = 0.0,
                createdAtUtc = utc,
                createdAtEpochMs = nowMs,
            ),
            CampaignEntity(
                id = "camp_garcia_sound",
                name = "GarciaSound — 432/528 Hz Sonic Lab Rollout",
                brandTemplate = BrandCampaignTemplate.GARCIA_SOUND.code,
                objective = "Showcase lossless WAV stems and harmonic resonance for 'feazer burn'",
                targetSongTitle = "feazer burn",
                targetVideoAssetId = "asset_feazer_burn",
                targetPlatformsCsv = "INSTAGRAM,TIKTOK,YOUTUBE,TELEGRAM",
                dailyScheduleRule = "DAILY",
                status = "ACTIVE",
                adSpendApproved = false,
                budgetLimitUsd = 0.0,
                createdAtUtc = utc,
                createdAtEpochMs = nowMs - 1000L,
            ),
            CampaignEntity(
                id = "camp_zeplin_records",
                name = "Zeplin Records — DSP & Music Poster Launch",
                brandTemplate = BrandCampaignTemplate.ZEPLIN_RECORDS.code,
                objective = "Convert short-form video viewers into Spotify/RouteNote streams for 'one time'",
                targetSongTitle = "one time",
                targetVideoAssetId = "asset_one_time",
                targetPlatformsCsv = "INSTAGRAM,TIKTOK,YOUTUBE,FACEBOOK",
                dailyScheduleRule = "RECURRING",
                status = "ACTIVE",
                adSpendApproved = false,
                budgetLimitUsd = 0.0,
                createdAtUtc = utc,
                createdAtEpochMs = nowMs - 2000L,
            ),
            CampaignEntity(
                id = "camp_anika_inc",
                name = "Anika Inc — Unified Ecosystem & 2M Audience Blitz",
                brandTemplate = BrandCampaignTemplate.ANIKA_INC.code,
                objective = "Cross-promote Anika Inc music catalog, Visual Worlds, and community channels cleanly",
                targetSongTitle = "MONOLITH",
                targetVideoAssetId = "asset_monolith",
                targetPlatformsCsv = "FACEBOOK,INSTAGRAM,TIKTOK,YOUTUBE,TELEGRAM,THREADS",
                dailyScheduleRule = "DAILY",
                status = "ACTIVE",
                adSpendApproved = false,
                budgetLimitUsd = 0.0,
                createdAtUtc = utc,
                createdAtEpochMs = nowMs - 3000L,
            ),
        )
    }

    fun buildDraftEntity(
        campaign: CampaignEntity,
        asset: ContentAssetEntity?,
        platform: SocialPlatform,
        title: String,
        hookLine: String,
        caption: String,
        hashtags: String,
        callToAction: String,
        modelUsed: String,
        isDuplicate: Boolean,
    ): ContentDraftEntity {
        val nowMs = System.currentTimeMillis()
        val spec = MuseVideoDistribution.adaptSpecForPlatform(
            assetId = asset?.id.orEmpty(),
            assetTitle = asset?.title ?: title,
            songTitle = asset?.songTitle ?: campaign.targetSongTitle,
            mediaUrl = asset?.mediaUrlOrPath.orEmpty(),
            durationSec = asset?.durationSec ?: 45,
            platform = platform,
        )
        return ContentDraftEntity(
            id = "draft-${UUID.randomUUID().toString().take(8)}",
            campaignId = campaign.id,
            contentAssetId = asset?.id,
            platform = platform.code,
            brandOwner = BrandCampaignTemplate.entries.firstOrNull { it.code == campaign.brandTemplate }?.displayName ?: "Anika Inc",
            title = title.trim(),
            caption = caption.trim(),
            hashtags = hashtags.trim(),
            callToAction = callToAction.trim(),
            hookLine = hookLine.trim(),
            mediaSpecSummary = "${spec.targetFormatLabel} • ${spec.aspectRatio} • ${spec.validationNote}",
            contentHash = computeContentHash(platform.code, title, caption),
            isDuplicateFlagged = isDuplicate,
            modelUsed = modelUsed,
            status = if (spec.isMediaValidated) "PLATFORM_ADAPTED" else "DRAFT",
            createdAtEpochMs = nowMs,
            updatedAtEpochMs = nowMs,
        )
    }
}
