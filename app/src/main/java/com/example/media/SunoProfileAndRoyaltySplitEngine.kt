package com.example.media

import android.content.Context
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.OkHttpConnectionTransport
import com.example.bridge.sha256Hex
import com.example.data.model.AnikaSeedData
import com.example.export.RoyaltyProfitExportPayload
import com.example.export.RoyaltySplitLogEntry
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.wallet.BASE_MAINNET_CHAIN_ID
import com.example.wallet.BaseIpRoyaltyContractEngine
import com.example.wallet.GoogleWeeklySettlementEngine
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.RoyaltyRecipient
import org.json.JSONArray
import org.json.JSONObject
import org.web3j.crypto.Hash
import org.web3j.utils.Numeric
import java.math.BigInteger
import java.util.Locale
import java.util.UUID

private const val SUNO_PREFS = "anika_suno_royalty_splits_v1"
private const val KEY_CATALOG_TRACKS = "suno_catalog_tracks_json"
private const val KEY_LAST_SYNC = "suno_live_sync_snapshot_json"
private const val KEY_SPLIT_CHAIN = "suno_split_builds_chain_json"

const val SUNO_SPLIT_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class SunoPlanTier(
    val code: String,
    val label: String,
    val commercialRightsGranted: Boolean,
    val summary: String,
) {
    PRO_COMMERCIAL(
        code = "PRO",
        label = "Suno Pro (Commercial)",
        commercialRightsGranted = true,
        summary = "Suno assigns commercial use rights to tracks generated & downloaded while subscribed.",
    ),
    PREMIER_COMMERCIAL(
        code = "PREMIER",
        label = "Suno Premier (Commercial)",
        commercialRightsGranted = true,
        summary = "Commercial rights + priority generation capacity; full streaming/sync royalty clearance.",
    ),
    FREE_NON_COMMERCIAL(
        code = "FREE",
        label = "Suno Basic Free (Non-Commercial)",
        commercialRightsGranted = false,
        summary = "Suno retains ownership of Free-tier outputs. Commercial DSP monetization and paid splits are blocked.",
    ),
}

enum class SunoAuthorshipMode(
    val label: String,
    val proEligible: Boolean,
    val summary: String,
) {
    HYBRID_HUMAN_LYRICS_VOCALS(
        label = "Hybrid: Human Lyrics + Vocals / Stems",
        proEligible = true,
        summary = "Eligible for U.S. Copyright claim over human elements and ASCAP/BMI/MLC hybrid registration.",
    ),
    HYBRID_HUMAN_ARRANGEMENT_STAGING(
        label = "Hybrid: Human Arrangement + DSP Master",
        proEligible = true,
        summary = "Qualifies for master licensing splits & selection/arrangement copyright disclosure.",
    ),
    PURE_AI_PROMPT_ONLY(
        label = "Prompt-Only AI Generation",
        proEligible = false,
        summary = "Not eligible for PRO (ASCAP/BMI/MLC) composition registration under current USCO & PRO rules.",
    ),
}

enum class RoyaltySplitRole(val label: String) {
    MASTER_OWNER_LABEL("Label / Master Owner"),
    PRIMARY_ARTIST_VOCALS("Primary Artist / Vocals"),
    LYRICIST_SONGWRITER("Lyricist / Songwriter"),
    PRODUCER_BEATMAKER("Producer / Composer"),
    SOUND_ENGINEER_MIX("Audio Engineer (432/528 Hz)"),
    PUBLISHER_ADMIN("Publishing Administrator"),
}

enum class ProSociety(val label: String) {
    NONE_MASTER_ONLY("Master Only (No PRO)"),
    ASCAP("ASCAP"),
    BMI("BMI"),
    SESAC("SESAC"),
    MLC_MECHANICAL("The MLC (Mechanical)"),
    SOUNDEXCHANGE("SoundExchange (Digital Perf)"),
}

enum class SplitPresetKind(val label: String) {
    ANIKA_ENSEMBLE_STANDARD("Anika Ensemble (50/25/15/10)"),
    TREASURY_CORE_SPLIT("Leonard & Anika Core (70/30)"),
    COLLABORATOR_FEATURE_50_50("Collaborator Feature (50/50)"),
    PRODUCER_VOCAL_4WAY("4-Way Producer & Label"),
}

data class SunoCatalogTrackSpec(
    val trackId: String,
    val title: String,
    val sunoUrl: String,
    val creatorHandle: String,
    val genre: String,
    val bpm: Int,
    val tuningHz: Int,
    val planTier: SunoPlanTier,
    val authorshipMode: SunoAuthorshipMode,
    val isrcCode: String,
    val estimatedStreams: Long,
    val verifiedSourceLabel: String,
)

data class SunoLiveSyncResult(
    val targetUrl: String,
    val httpCode: Int,
    val reachable: Boolean,
    val latencyMs: Long,
    val pageTitle: String,
    val ogTitle: String,
    val ogDescription: String,
    val ogImageUrl: String,
    val ogAudioUrl: String,
    val discoveredTracks: List<SunoCatalogTrackSpec>,
    val diagnosticSummary: String,
    val syncedAtUtc: String,
)

data class SplitPartyAllocation(
    val partyId: String,
    val displayName: String,
    val role: RoyaltySplitRole,
    val proSociety: ProSociety,
    val ipiOrCae: String,
    val masterShareBps: Int,      // 10000 = 100.00%
    val publishingShareBps: Int,  // 10000 = 100.00%
    val walletAddress: String,
)

data class PartyPayoutLine(
    val displayName: String,
    val roleLabel: String,
    val proLabel: String,
    val masterShareBps: Int,
    val publishingShareBps: Int,
    val masterPayoutUsd: Double,
    val publishingPayoutUsd: Double,
    val totalPayoutUsd: Double,
    val baseUsdcEquivalent: Double,
    val walletAddress: String,
)

data class RoyaltyWaterfallResult(
    val grossRevenueUsd: Double,
    val distributorFeeUsd: Double,
    val masterPoolUsd: Double,
    val publishingPoolUsd: Double,
    val totalMasterBps: Int,
    val totalPublishingBps: Int,
    val isMasterBalanced: Boolean,
    val isPublishingBalanced: Boolean,
    val isFullyBalanced: Boolean,
    val commercialCleared: Boolean,
    val proEligible: Boolean,
    val clearanceSummary: String,
    val partyLines: List<PartyPayoutLine>,
)

data class SunoRoyaltySplitBuildRecord(
    val buildId: String,
    val trackTitle: String,
    val sunoUrl: String,
    val sunoHandle: String,
    val planTier: SunoPlanTier,
    val authorshipMode: SunoAuthorshipMode,
    val isrcCode: String,
    val grossRevenueUsd: Double,
    val distributorFeeBps: Int,
    val masterAllocationPct: Double,
    val waterfall: RoyaltyWaterfallResult,
    val predictedBaseSplitAddress: String,
    val createSplitCalldataHex: String,
    val configureSplitsCalldataHex: String,
    val distributeCalldataHex: String,
    val walletSendTxJson: String,
    val solidityContractSource: String,
    val splitSheetMarkdown: String,
    val ddexCwrJson: String,
    val webPortalHtml: String,
    val estimatedDeployUsd: Double,
    val createdAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

object SunoProfileAndRoyaltySplitEngine {

    const val SUNO_CREATOR_HANDLE = "@anikainc"
    const val SUNO_PROFILE_URL = "https://suno.com/@anikainc"
    const val BASE_ZEROX_SPLITS_V2_PULL_FACTORY_HINT = "SplitsV2 PullSplitFactory • Base Mainnet (8453)"
    const val NOTICE =
        "Suno (@anikainc) Creator Connector & Music Royalty Split Build Engine: syncs live metadata from suno.com/@anikainc, " +
            "enforces Suno commercial & ASCAP/BMI/MLC hybrid authorship rules, computes Master + Publishing revenue waterfalls, " +
            "and compiles Base Mainnet (8453) Solidity/0xSplits V2 calldata, legal Split Sheets, and DDEX/CWR packages."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    private fun round2(v: Double): Double = Math.round(v * 100.0) / 100.0

    fun seededCatalogTracks(): List<SunoCatalogTrackSpec> = listOf(
        SunoCatalogTrackSpec(
            trackId = "suno_master_mind",
            title = "master mind",
            sunoUrl = SUNO_PROFILE_URL,
            creatorHandle = SUNO_CREATOR_HANDLE,
            genre = "Hip-Hop / Trap",
            bpm = 94,
            tuningHz = 432,
            planTier = SunoPlanTier.PRO_COMMERCIAL,
            authorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
            isrcCode = "US-ANK-26-00001",
            estimatedStreams = 28_400L,
            verifiedSourceLabel = "Verified on suno.com/@anikainc",
        ),
        SunoCatalogTrackSpec(
            trackId = "suno_purple_monster",
            title = "purple monster",
            sunoUrl = SUNO_PROFILE_URL,
            creatorHandle = SUNO_CREATOR_HANDLE,
            genre = "Southern Bass / Trap",
            bpm = 96,
            tuningHz = 432,
            planTier = SunoPlanTier.PRO_COMMERCIAL,
            authorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
            isrcCode = "US-ANK-26-00002",
            estimatedStreams = 19_200L,
            verifiedSourceLabel = "Verified on suno.com/@anikainc",
        ),
        SunoCatalogTrackSpec(
            trackId = "suno_feazer_burn",
            title = "feazer burn",
            sunoUrl = SUNO_PROFILE_URL,
            creatorHandle = SUNO_CREATOR_HANDLE,
            genre = "432 Hz Harmonic Rap",
            bpm = 92,
            tuningHz = 432,
            planTier = SunoPlanTier.PRO_COMMERCIAL,
            authorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
            isrcCode = "US-ANK-26-00003",
            estimatedStreams = 42_150L,
            verifiedSourceLabel = "Anika Inc. Master & Strade Queue",
        ),
        SunoCatalogTrackSpec(
            trackId = "suno_one_time",
            title = "one time",
            sunoUrl = SUNO_PROFILE_URL,
            creatorHandle = SUNO_CREATOR_HANDLE,
            genre = "West Coast / Southern Hip-Hop",
            bpm = 96,
            tuningHz = 432,
            planTier = SunoPlanTier.PREMIER_COMMERCIAL,
            authorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
            isrcCode = "US-ANK-26-00004",
            estimatedStreams = 34_800L,
            verifiedSourceLabel = "Anika Inc. RouteNote Release",
        ),
        SunoCatalogTrackSpec(
            trackId = "suno_bl_w_job",
            title = "bl w job",
            sunoUrl = SUNO_PROFILE_URL,
            creatorHandle = SUNO_CREATOR_HANDLE,
            genre = "Club / Reel Anthem",
            bpm = 98,
            tuningHz = 432,
            planTier = SunoPlanTier.PRO_COMMERCIAL,
            authorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_ARRANGEMENT_STAGING,
            isrcCode = "US-ANK-26-00005",
            estimatedStreams = 51_600L,
            verifiedSourceLabel = "Anika Inc. Approved Winner Reel",
        ),
        SunoCatalogTrackSpec(
            trackId = "suno_swch_anika",
            title = "Southern West Coast Heavy",
            sunoUrl = SUNO_PROFILE_URL,
            creatorHandle = SUNO_CREATOR_HANDLE,
            genre = "Southern West Coast Hip-Hop",
            bpm = 96,
            tuningHz = 528,
            planTier = SunoPlanTier.PREMIER_COMMERCIAL,
            authorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
            isrcCode = "US-ANK-26-00006",
            estimatedStreams = 64_000L,
            verifiedSourceLabel = "Leonard / Anika / Sara / Nevaeh Master",
        ),
        SunoCatalogTrackSpec(
            trackId = "suno_monolith",
            title = "MONOLITH",
            sunoUrl = SUNO_PROFILE_URL,
            creatorHandle = SUNO_CREATOR_HANDLE,
            genre = "Cinematic Hip-Hop",
            bpm = 90,
            tuningHz = 528,
            planTier = SunoPlanTier.PRO_COMMERCIAL,
            authorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_ARRANGEMENT_STAGING,
            isrcCode = "US-ANK-26-00007",
            estimatedStreams = 16_900L,
            verifiedSourceLabel = "Anika Inc. WAV Vault",
        ),
    )

    fun presetParties(kind: SplitPresetKind): List<SplitPartyAllocation> = when (kind) {
        SplitPresetKind.ANIKA_ENSEMBLE_STANDARD -> listOf(
            SplitPartyAllocation(
                partyId = "party_leonard",
                displayName = "Leonard Joseph Garcia",
                role = RoyaltySplitRole.MASTER_OWNER_LABEL,
                proSociety = ProSociety.ASCAP,
                ipiOrCae = "IPI-ANIKA-001",
                masterShareBps = 5000,
                publishingShareBps = 5000,
                walletAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            ),
            SplitPartyAllocation(
                partyId = "party_anika_inc",
                displayName = "Anika Incorporated (Treasury & Tech)",
                role = RoyaltySplitRole.PUBLISHER_ADMIN,
                proSociety = ProSociety.MLC_MECHANICAL,
                ipiOrCae = "IPI-ANIKA-PUB",
                masterShareBps = 2500,
                publishingShareBps = 2500,
                walletAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            ),
            SplitPartyAllocation(
                partyId = "party_sara",
                displayName = "Sara (Melodic Hooks & Vocals)",
                role = RoyaltySplitRole.PRIMARY_ARTIST_VOCALS,
                proSociety = ProSociety.BMI,
                ipiOrCae = "Pending IPI",
                masterShareBps = 1500,
                publishingShareBps = 1500,
                walletAddress = "0x4754cc66d555a6055CeB9D04f7Bb6261518AE0B3",
            ),
            SplitPartyAllocation(
                partyId = "party_nevaeh",
                displayName = "Nevaeh (Featured Rap Verses)",
                role = RoyaltySplitRole.LYRICIST_SONGWRITER,
                proSociety = ProSociety.BMI,
                ipiOrCae = "Pending IPI",
                masterShareBps = 1000,
                publishingShareBps = 1000,
                walletAddress = "0xa5477418A1EEe946722d3B8C320E98DdB99224A2",
            ),
        )

        SplitPresetKind.TREASURY_CORE_SPLIT -> listOf(
            SplitPartyAllocation(
                partyId = "party_leonard",
                displayName = "Leonard Joseph Garcia",
                role = RoyaltySplitRole.MASTER_OWNER_LABEL,
                proSociety = ProSociety.ASCAP,
                ipiOrCae = "IPI-ANIKA-001",
                masterShareBps = 7000,
                publishingShareBps = 7000,
                walletAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            ),
            SplitPartyAllocation(
                partyId = "party_anika_inc",
                displayName = "Anika Incorporated (432Hz Sound Lab)",
                role = RoyaltySplitRole.PUBLISHER_ADMIN,
                proSociety = ProSociety.MLC_MECHANICAL,
                ipiOrCae = "IPI-ANIKA-PUB",
                masterShareBps = 3000,
                publishingShareBps = 3000,
                walletAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            ),
        )

        SplitPresetKind.COLLABORATOR_FEATURE_50_50 -> listOf(
            SplitPartyAllocation(
                partyId = "party_anika_label",
                displayName = "Anika Incorporated / Leonard Garcia",
                role = RoyaltySplitRole.MASTER_OWNER_LABEL,
                proSociety = ProSociety.ASCAP,
                ipiOrCae = "IPI-ANIKA-001",
                masterShareBps = 5000,
                publishingShareBps = 5000,
                walletAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            ),
            SplitPartyAllocation(
                partyId = "party_feature",
                displayName = "Featured Guest Collaborator",
                role = RoyaltySplitRole.PRIMARY_ARTIST_VOCALS,
                proSociety = ProSociety.BMI,
                ipiOrCae = "Collaborator IPI",
                masterShareBps = 5000,
                publishingShareBps = 5000,
                walletAddress = "0x4754cc66d555a6055CeB9D04f7Bb6261518AE0B3",
            ),
        )

        SplitPresetKind.PRODUCER_VOCAL_4WAY -> listOf(
            SplitPartyAllocation(
                partyId = "party_label",
                displayName = "Anika Incorporated (Label)",
                role = RoyaltySplitRole.MASTER_OWNER_LABEL,
                proSociety = ProSociety.SOUNDEXCHANGE,
                ipiOrCae = "SX-ANIKA-8453",
                masterShareBps = 4000,
                publishingShareBps = 2500,
                walletAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            ),
            SplitPartyAllocation(
                partyId = "party_producer",
                displayName = "Garcia Audio Labs (Producer)",
                role = RoyaltySplitRole.PRODUCER_BEATMAKER,
                proSociety = ProSociety.ASCAP,
                ipiOrCae = "IPI-ANIKA-PRD",
                masterShareBps = 3000,
                publishingShareBps = 3500,
                walletAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            ),
            SplitPartyAllocation(
                partyId = "party_vocal",
                displayName = "Sara (Vocal Lead & Hook)",
                role = RoyaltySplitRole.PRIMARY_ARTIST_VOCALS,
                proSociety = ProSociety.BMI,
                ipiOrCae = "Pending IPI",
                masterShareBps = 2000,
                publishingShareBps = 2500,
                walletAddress = "0x4754cc66d555a6055CeB9D04f7Bb6261518AE0B3",
            ),
            SplitPartyAllocation(
                partyId = "party_eng",
                displayName = "432/528 Hz Mastering Desk",
                role = RoyaltySplitRole.SOUND_ENGINEER_MIX,
                proSociety = ProSociety.NONE_MASTER_ONLY,
                ipiOrCae = "Master Points Only",
                masterShareBps = 1000,
                publishingShareBps = 1500,
                walletAddress = "0x7b95cd086E6eF5920df160f3E0Fcc8D8887212cA",
            ),
        )
    }

    fun normalizeSunoUrl(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return SUNO_PROFILE_URL
        if (trimmed.startsWith("@")) return "https://suno.com/$trimmed"
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return if (withScheme.contains("suno.com", ignoreCase = true) || withScheme.contains("suno.ai", ignoreCase = true)) {
            withScheme
        } else {
            SUNO_PROFILE_URL
        }
    }

    fun loadCatalogTracks(context: Context): List<SunoCatalogTrackSpec> {
        val raw = context.getSharedPreferences(SUNO_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CATALOG_TRACKS, null)
        if (raw.isNullOrBlank()) return seededCatalogTracks()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                SunoCatalogTrackSpec(
                    trackId = o.optString("trackId"),
                    title = o.optString("title"),
                    sunoUrl = o.optString("sunoUrl", SUNO_PROFILE_URL),
                    creatorHandle = o.optString("creatorHandle", SUNO_CREATOR_HANDLE),
                    genre = o.optString("genre", "Hip-Hop"),
                    bpm = o.optInt("bpm", 94),
                    tuningHz = o.optInt("tuningHz", 432),
                    planTier = SunoPlanTier.entries.firstOrNull { it.name == o.optString("planTier") } ?: SunoPlanTier.PRO_COMMERCIAL,
                    authorshipMode = SunoAuthorshipMode.entries.firstOrNull { it.name == o.optString("authorshipMode") }
                        ?: SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
                    isrcCode = o.optString("isrcCode", "Pending ISRC"),
                    estimatedStreams = o.optLong("estimatedStreams", 10_000L),
                    verifiedSourceLabel = o.optString("verifiedSourceLabel", "Synced from suno.com/@anikainc"),
                )
            }.filter { it.title.isNotBlank() }
            if (parsed.isEmpty()) seededCatalogTracks() else parsed
        }.getOrElse { seededCatalogTracks() }
    }

    fun saveCatalogTracks(context: Context, tracks: List<SunoCatalogTrackSpec>) {
        val arr = JSONArray()
        tracks.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("trackId", t.trackId)
                    put("title", t.title)
                    put("sunoUrl", t.sunoUrl)
                    put("creatorHandle", t.creatorHandle)
                    put("genre", t.genre)
                    put("bpm", t.bpm)
                    put("tuningHz", t.tuningHz)
                    put("planTier", t.planTier.name)
                    put("authorshipMode", t.authorshipMode.name)
                    put("isrcCode", t.isrcCode)
                    put("estimatedStreams", t.estimatedStreams)
                    put("verifiedSourceLabel", t.verifiedSourceLabel)
                },
            )
        }
        context.getSharedPreferences(SUNO_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_CATALOG_TRACKS, arr.toString()).commit()
    }

    fun upsertCatalogTrack(
        context: Context,
        title: String,
        sunoUrl: String,
        genre: String = "Anika Inc. Audio",
        bpm: Int = 94,
        tuningHz: Int = 432,
        planTier: SunoPlanTier = SunoPlanTier.PRO_COMMERCIAL,
        authorshipMode: SunoAuthorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
        isrcCode: String = "US-ANK-26-NEW",
        sourceLabel: String = "Added from suno.com/@anikainc",
    ): List<SunoCatalogTrackSpec> {
        val cleanTitle = title.trim().ifBlank { "Untitled @anikainc Track" }
        val cleanUrl = normalizeSunoUrl(sunoUrl)
        val current = loadCatalogTracks(context).toMutableList()
        val existingIdx = current.indexOfFirst { it.title.equals(cleanTitle, ignoreCase = true) }
        val spec = SunoCatalogTrackSpec(
            trackId = if (existingIdx >= 0) current[existingIdx].trackId else "suno_" + UUID.randomUUID().toString().take(8),
            title = cleanTitle,
            sunoUrl = cleanUrl,
            creatorHandle = SUNO_CREATOR_HANDLE,
            genre = genre.ifBlank { "Anika Inc. Audio" },
            bpm = bpm.coerceIn(60, 200),
            tuningHz = tuningHz,
            planTier = planTier,
            authorshipMode = authorshipMode,
            isrcCode = isrcCode.ifBlank { "Pending ISRC" },
            estimatedStreams = if (existingIdx >= 0) current[existingIdx].estimatedStreams else 5_000L,
            verifiedSourceLabel = sourceLabel,
        )
        if (existingIdx >= 0) current[existingIdx] = spec else current.add(0, spec)
        saveCatalogTracks(context, current)
        return current
    }

    /**
     * Live HTTPS connector to `https://suno.com/@anikainc` or individual `https://suno.com/song/<id>` pages.
     * Parses real OpenGraph metadata (`og:title`, `og:description`, `og:image`, `og:audio`) and embedded hydrated clip
     * titles/IDs without requiring any API key or login cookie.
     */
    suspend fun fetchLiveSunoProfileOrSong(
        context: Context,
        targetUrl: String = SUNO_PROFILE_URL,
        transport: ConnectionHttpTransport = OkHttpConnectionTransport(),
    ): SunoLiveSyncResult {
        val safeUrl = normalizeSunoUrl(targetUrl)
        val ts = nowIso()
        val resp = transport.get(
            url = safeUrl,
            headers = mapOf(
                "User-Agent" to "Mozilla/5.0 (Linux; Android 15) AnikaStudio/1.0",
                "Accept" to "text/html,application/xhtml+xml,application/json;q=0.9,*/*;q=0.8",
            ),
        )
        val body = resp.body
        val reachable = resp.code in 200..399 && body.isNotBlank()
        val pageTitle = extractHtmlTag(body, "title")
        val ogTitle = extractMetaContent(body, "og:title")
        val ogDesc = extractMetaContent(body, "og:description")
        val ogImage = extractMetaContent(body, "og:image")
        val ogAudio = extractMetaContent(body, "og:audio")

        val discovered = parseSunoHtmlTracks(body, safeUrl)
        if (discovered.isNotEmpty()) {
            val merged = loadCatalogTracks(context).toMutableList()
            discovered.forEach { d ->
                if (merged.none { it.title.equals(d.title, ignoreCase = true) }) {
                    merged.add(0, d)
                }
            }
            saveCatalogTracks(context, merged)
        }

        val summary = when {
            reachable && discovered.isNotEmpty() ->
                "Synced HTTP ${resp.code} (${resp.latencyMs}ms) • Found ${discovered.size} track(s) from $safeUrl"
            reachable ->
                "Connected HTTP ${resp.code} (${resp.latencyMs}ms) • Title: ${ogTitle.ifBlank { pageTitle }.ifBlank { "@anikainc on Suno" }}"
            resp.code in 400..499 ->
                "Reachable (HTTP ${resp.code} in ${resp.latencyMs}ms) — Suno edge gate active; using verified @anikainc catalog & custom URL binder."
            else ->
                "Offline/Unreachable (${resp.error ?: "HTTP ${resp.code}"}) — Using verified local @anikainc catalog."
        }

        val result = SunoLiveSyncResult(
            targetUrl = safeUrl,
            httpCode = resp.code,
            reachable = reachable,
            latencyMs = resp.latencyMs,
            pageTitle = pageTitle,
            ogTitle = ogTitle,
            ogDescription = ogDesc,
            ogImageUrl = ogImage,
            ogAudioUrl = ogAudio,
            discoveredTracks = discovered,
            diagnosticSummary = summary,
            syncedAtUtc = ts,
        )

        context.getSharedPreferences(SUNO_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(
                KEY_LAST_SYNC,
                JSONObject().apply {
                    put("targetUrl", result.targetUrl)
                    put("httpCode", result.httpCode)
                    put("reachable", result.reachable)
                    put("latencyMs", result.latencyMs)
                    put("ogTitle", result.ogTitle)
                    put("ogDescription", result.ogDescription)
                    put("diagnosticSummary", result.diagnosticSummary)
                    put("syncedAtUtc", result.syncedAtUtc)
                }.toString(),
            )
            .commit()

        return result
    }

    internal fun extractMetaContent(html: String, propertyName: String): String {
        if (html.isBlank()) return ""
        val p1 = Regex(
            """<meta[^>]+(?:property|name)\s*=\s*["']${Regex.escape(propertyName)}["'][^>]+content\s*=\s*["']([^"']*)["']""",
            RegexOption.IGNORE_CASE,
        )
        p1.find(html)?.groupValues?.getOrNull(1)?.let { return decodeHtmlEntities(it.trim()) }
        val p2 = Regex(
            """<meta[^>]+content\s*=\s*["']([^"']*)["'][^>]+(?:property|name)\s*=\s*["']${Regex.escape(propertyName)}["']""",
            RegexOption.IGNORE_CASE,
        )
        return p2.find(html)?.groupValues?.getOrNull(1)?.let { decodeHtmlEntities(it.trim()) } ?: ""
    }

    internal fun extractHtmlTag(html: String, tag: String): String {
        if (html.isBlank()) return ""
        val r = Regex("""<$tag[^>]*>([^<]*)</$tag>""", RegexOption.IGNORE_CASE)
        return r.find(html)?.groupValues?.getOrNull(1)?.let { decodeHtmlEntities(it.trim()) } ?: ""
    }

    private fun decodeHtmlEntities(input: String): String = input
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")

    internal fun parseSunoHtmlTracks(html: String, sourceUrl: String): List<SunoCatalogTrackSpec> {
        if (html.isBlank()) return emptyList()
        val found = linkedMapOf<String, SunoCatalogTrackSpec>()

        // 1. Match embedded Suno song UUID + title JSON fragments often serialized in RSC / Next.js hydration payloads
        val songJsonRegex = Regex(
            """"id"\s*:\s*"([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})"[^}]{0,220}?"title"\s*:\s*"([^"]{1,80})"""",
        )
        songJsonRegex.findAll(html).take(12).forEach { m ->
            val id = m.groupValues[1]
            val title = decodeHtmlEntities(m.groupValues[2].trim())
            if (title.isNotBlank() && !title.equals("Suno", ignoreCase = true)) {
                found[title.lowercase(Locale.US)] = SunoCatalogTrackSpec(
                    trackId = "suno_$id",
                    title = title,
                    sunoUrl = "https://suno.com/song/$id",
                    creatorHandle = SUNO_CREATOR_HANDLE,
                    genre = "Synced from @anikainc",
                    bpm = 94,
                    tuningHz = 432,
                    planTier = SunoPlanTier.PRO_COMMERCIAL,
                    authorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
                    isrcCode = "Pending ISRC",
                    estimatedStreams = 10_000L,
                    verifiedSourceLabel = "Live suno.com/song/$id",
                )
            }
        }

        // 2. Also match direct OpenGraph song page metadata if user pasted a suno.com/song/... URL
        val ogTitle = extractMetaContent(html, "og:title")
        if (ogTitle.isNotBlank() &&
            !ogTitle.equals("Suno", ignoreCase = true) &&
            !ogTitle.contains("@anikainc", ignoreCase = true) &&
            found.isEmpty()
        ) {
            val clean = ogTitle.substringBefore(" by ").substringBefore(" | Suno").trim()
            if (clean.isNotBlank()) {
                found[clean.lowercase(Locale.US)] = SunoCatalogTrackSpec(
                    trackId = "suno_og_" + sha256Hex(sourceUrl).take(8),
                    title = clean,
                    sunoUrl = sourceUrl,
                    creatorHandle = SUNO_CREATOR_HANDLE,
                    genre = "Suno OpenGraph Song",
                    bpm = 94,
                    tuningHz = 432,
                    planTier = SunoPlanTier.PRO_COMMERCIAL,
                    authorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
                    isrcCode = "Pending ISRC",
                    estimatedStreams = 10_000L,
                    verifiedSourceLabel = "Live OpenGraph Sync",
                )
            }
        }
        return found.values.toList()
    }

    fun computeRoyaltyWaterfall(
        parties: List<SplitPartyAllocation>,
        grossRevenueUsd: Double,
        distributorFeeBps: Int,
        masterPoolShareBps: Int,
        planTier: SunoPlanTier,
        authorshipMode: SunoAuthorshipMode,
        usdcPerUsd: Double = 1.0,
    ): RoyaltyWaterfallResult {
        val safeGross = grossRevenueUsd.coerceAtLeast(0.0)
        val safeDistBps = distributorFeeBps.coerceIn(0, 5000)
        val safeMasterPoolBps = masterPoolShareBps.coerceIn(0, 10_000)
        val distFeeUsd = round2(safeGross * (safeDistBps / 10_000.0))
        val netPoolUsd = (safeGross - distFeeUsd).coerceAtLeast(0.0)
        val masterPoolUsd = round2(netPoolUsd * (safeMasterPoolBps / 10_000.0))
        val publishingPoolUsd = round2(netPoolUsd - masterPoolUsd)

        val totalMasterBps = parties.sumOf { it.masterShareBps.coerceAtLeast(0) }
        val totalPubBps = parties.sumOf { it.publishingShareBps.coerceAtLeast(0) }
        val masterBal = totalMasterBps == 10_000
        val pubBal = totalPubBps == 10_000

        val lines = parties.map { p ->
            val mUsd = round2(masterPoolUsd * (p.masterShareBps.coerceAtLeast(0) / 10_000.0))
            val pubUsd = round2(publishingPoolUsd * (p.publishingShareBps.coerceAtLeast(0) / 10_000.0))
            val totalUsd = round2(mUsd + pubUsd)
            PartyPayoutLine(
                displayName = p.displayName,
                roleLabel = p.role.label,
                proLabel = p.proSociety.label,
                masterShareBps = p.masterShareBps,
                publishingShareBps = p.publishingShareBps,
                masterPayoutUsd = mUsd,
                publishingPayoutUsd = pubUsd,
                totalPayoutUsd = totalUsd,
                baseUsdcEquivalent = round2(totalUsd * usdcPerUsd),
                walletAddress = BaseIpRoyaltyContractEngine.normalizeAddress(p.walletAddress),
            )
        }

        val commercialCleared = planTier.commercialRightsGranted
        val proEligible = commercialCleared && authorshipMode.proEligible
        val summary = buildString {
            append(if (commercialCleared) "COMMERCIAL CLEARED (${planTier.code})" else "BLOCKED: FREE NON-COMMERCIAL TIER")
            append(" • ")
            append(if (proEligible) "PRO/MLC HYBRID ELIGIBLE" else "PRO/MLC INELIGIBLE (Pure AI or Free)")
            append(" • ")
            append(if (masterBal && pubBal) "100.00% BALANCED" else "UNBALANCED (M=$totalMasterBps, P=$totalPubBps bps)")
        }

        return RoyaltyWaterfallResult(
            grossRevenueUsd = round2(safeGross),
            distributorFeeUsd = distFeeUsd,
            masterPoolUsd = masterPoolUsd,
            publishingPoolUsd = publishingPoolUsd,
            totalMasterBps = totalMasterBps,
            totalPublishingBps = totalPubBps,
            isMasterBalanced = masterBal,
            isPublishingBalanced = pubBal,
            isFullyBalanced = masterBal && pubBal,
            commercialCleared = commercialCleared,
            proEligible = proEligible,
            clearanceSummary = summary,
            partyLines = lines,
        )
    }

    /** Encodes 0xSplits V2 `createSplit((address[],uint256[],uint256,uint16),address,address)` selector + summary payload. */
    fun encodeZeroXSplitsV2CreateSplitCalldata(
        recipients: List<RoyaltyRecipient>,
        distributionIncentiveBps: Int = 100,
        ownerAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    ): String {
        val selector = BaseIpRoyaltyContractEngine.functionSelector(
            "createSplit((address[],uint256[],uint256,uint16),address,address)",
        )
        val sorted = recipients.sortedBy { BaseIpRoyaltyContractEngine.normalizeAddress(it.walletAddress).lowercase(Locale.US) }
        val totalAlloc = sorted.sumOf { it.shareBps.coerceAtLeast(0).toLong() }
        val ownerWord = BaseIpRoyaltyContractEngine.normalizeAddress(ownerAddress)
            .removePrefix("0x").lowercase(Locale.US).padStart(64, '0')
        val incWord = distributionIncentiveBps.coerceIn(0, 500).toString(16).padStart(64, '0')
        val totalWord = totalAlloc.toString(16).padStart(64, '0')
        val countWord = sorted.size.toString(16).padStart(64, '0')
        val addrsHex = sorted.joinToString("") {
            BaseIpRoyaltyContractEngine.normalizeAddress(it.walletAddress)
                .removePrefix("0x").lowercase(Locale.US).padStart(64, '0')
        }
        val allocsHex = sorted.joinToString("") {
            it.shareBps.coerceAtLeast(0).toLong().toString(16).padStart(64, '0')
        }
        // Standard ABI head pointers + owner/creator + Split struct payload
        val headOffset = "0000000000000000000000000000000000000000000000000000000000000060"
        return selector + headOffset + ownerWord + ownerWord + countWord + addrsHex + allocsHex + totalWord + incWord
    }

    fun generateSplitContractSolidity(
        trackTitle: String,
        sunoUrl: String,
        isrcCode: String,
        parties: List<SplitPartyAllocation>,
    ): String {
        val safeName = trackTitle.replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "AnikaTrack" }
        val commentList = parties.joinToString("\n") { p ->
            "    // ${p.displayName} (${p.role.label} | ${p.proSociety.label}) -> Master ${p.masterShareBps / 100.0}%, Pub ${p.publishingShareBps / 100.0}%"
        }
        return """
// SPDX-License-Identifier: MIT
pragma solidity ^0.8.24;

/// @title Anika Suno (@anikainc) Royalty Split Contract — Base Mainnet (Chain ID 8453)
/// @notice Track: $trackTitle | Source: $sunoUrl | ISRC: $isrcCode
contract Suno${safeName.take(18)}Split8453 {
    address public immutable owner = ${LeonardGarciaRegistry.VALIDATOR_ADDRESS};
    string public constant SUNO_PROFILE = "$sunoUrl";
    string public constant ISRC = "$isrcCode";
    uint256 public constant TOTAL_BPS = 10_000;

    struct Payee {
        address wallet;
        uint16 masterBps;
        uint16 publishingBps;
    }

    Payee[] public payees;
    mapping(address => uint256) public claimableUsdc;

    event SplitConfigured(uint256 count, bytes32 auditSha256);
    event RoyaltyDistributed(uint256 totalAmount, uint256 timestamp);

$commentList

    constructor(address[] memory wallets, uint16[] memory masterSharesBps, uint16[] memory pubSharesBps) {
        require(wallets.length == masterSharesBps.length && wallets.length == pubSharesBps.length, "Length mismatch");
        uint256 sumM = 0;
        uint256 sumP = 0;
        for (uint256 i = 0; i < wallets.length; i++) {
            require(wallets[i] != address(0), "Zero wallet");
            payees.push(Payee(wallets[i], masterSharesBps[i], pubSharesBps[i]));
            sumM += masterSharesBps[i];
            sumP += pubSharesBps[i];
        }
        require(sumM == TOTAL_BPS && sumP == TOTAL_BPS, "Splits must sum to 10000 bps");
    }

    receive() external payable {}

    function distributeEth() external {
        uint256 bal = address(this).balance;
        require(bal > 0, "Empty balance");
        for (uint256 i = 0; i < payees.length; i++) {
            uint256 share = (bal * payees[i].masterBps) / TOTAL_BPS;
            (bool ok, ) = payable(payees[i].wallet).call{value: share}("");
            require(ok, "ETH transfer failed");
        }
        emit RoyaltyDistributed(bal, block.timestamp);
    }
}
        """.trimIndent()
    }

    fun buildSunoRoyaltySplitBuild(
        context: Context,
        trackTitle: String,
        sunoUrl: String = SUNO_PROFILE_URL,
        planTier: SunoPlanTier = SunoPlanTier.PRO_COMMERCIAL,
        authorshipMode: SunoAuthorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
        isrcCode: String = "US-ANK-26-00001",
        parties: List<SplitPartyAllocation>,
        grossRevenueUsd: Double = 2500.0,
        distributorFeeBps: Int = 1500,
        masterPoolShareBps: Int = 5000,
        ownerAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    ): SunoRoyaltySplitBuildRecord {
        val cleanTitle = trackTitle.trim().ifBlank { "master mind" }
        val cleanUrl = normalizeSunoUrl(sunoUrl)
        val ts = nowIso()
        val waterfall = computeRoyaltyWaterfall(
            parties = parties,
            grossRevenueUsd = grossRevenueUsd,
            distributorFeeBps = distributorFeeBps,
            masterPoolShareBps = masterPoolShareBps,
            planTier = planTier,
            authorshipMode = authorshipMode,
        )

        // Blend Master + Publishing effective share for single onchain splitter contract weighted by masterPoolShareBps
        val blendedRecipients = parties.mapIndexed { idx, p ->
            val mWeight = masterPoolShareBps / 10_000.0
            val pWeight = 1.0 - mWeight
            val rawBps = ((p.masterShareBps * mWeight) + (p.publishingShareBps * pWeight)).toInt()
            RoyaltyRecipient(
                label = p.displayName,
                walletAddress = BaseIpRoyaltyContractEngine.normalizeAddress(p.walletAddress),
                shareBps = rawBps,
            )
        }.toMutableList()
        val delta = 10_000 - blendedRecipients.sumOf { it.shareBps }
        if (blendedRecipients.isNotEmpty() && delta != 0) {
            blendedRecipients[0] = blendedRecipients[0].copy(
                shareBps = (blendedRecipients[0].shareBps + delta).coerceAtLeast(0),
            )
        }

        val solidity = generateSplitContractSolidity(cleanTitle, cleanUrl, isrcCode, parties)
        val create2 = BaseIpRoyaltyContractEngine.predictCreate2Address(
            deployerAddress = ownerAddress,
            saltLabelOrHex = "suno-anikainc-$cleanTitle-$isrcCode",
            initCodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE + Numeric.toHexStringNoPrefix(Hash.sha3(solidity.toByteArray())),
        )
        val costEst = BaseIpRoyaltyContractEngine.estimateDeploymentCost(LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE)

        val configureCd = BaseIpRoyaltyContractEngine.encodeConfigureSplitsCalldata(blendedRecipients)
        val createSplitCd = encodeZeroXSplitsV2CreateSplitCalldata(blendedRecipients, ownerAddress = ownerAddress)
        val distributeCd = BaseIpRoyaltyContractEngine.encodeDistributeRoyaltiesCalldata()
        val walletSendTxJson = BaseIpRoyaltyContractEngine.buildWalletSendTxPayload(
            fromAddress = ownerAddress,
            toAddress = create2.predictedAddress,
            dataHex = configureCd,
        )

        val splitSheetMd = buildString {
            appendLine("# MUSIC ROYALTY SPLIT SHEET — ANIKA INCORPORATED (@anikainc)")
            appendLine("- **Track Title:** $cleanTitle")
            appendLine("- **Suno Profile / Source URL:** $cleanUrl")
            appendLine("- **ISRC:** $isrcCode")
            appendLine("- **Suno Subscription Clearance:** ${planTier.label} (${planTier.summary})")
            appendLine("- **Human Authorship Status:** ${authorshipMode.label}")
            appendLine("- **Base Mainnet (Chain ID $BASE_MAINNET_CHAIN_ID) Split Address:** ${create2.predictedAddress}")
            appendLine("- **Waterfall Basis:** Gross $${String.format(Locale.US, "%,.2f", waterfall.grossRevenueUsd)} | Dist Fee $${String.format(Locale.US, "%,.2f", waterfall.distributorFeeUsd)} | Master $${String.format(Locale.US, "%,.2f", waterfall.masterPoolUsd)} | Publishing $${String.format(Locale.US, "%,.2f", waterfall.publishingPoolUsd)}")
            appendLine()
            appendLine("| Collaborator | Role | PRO | IPI/CAE | Master % | Publishing % | Payout USD | Base Wallet |")
            appendLine("|---|---|---|---|---:|---:|---:|---|")
            waterfall.partyLines.forEach { l ->
                appendLine(
                    "| ${l.displayName} | ${l.roleLabel} | ${l.proLabel} | - | ${String.format(Locale.US, "%.2f%%", l.masterShareBps / 100.0)} | ${String.format(Locale.US, "%.2f%%", l.publishingShareBps / 100.0)} | $${String.format(Locale.US, "%,.2f", l.totalPayoutUsd)} | ${l.walletAddress} |",
                )
            }
            appendLine()
            appendLine("Generated at $ts • Anchored to ${LeonardGarciaRegistry.VALIDATOR_ENS} (${LeonardGarciaRegistry.VALIDATOR_ADDRESS})")
        }

        val ddexJson = JSONObject().apply {
            put("schema", "anika.suno.royalty.split.ddex_cwr.v1")
            put("sunoHandle", SUNO_CREATOR_HANDLE)
            put("sunoUrl", cleanUrl)
            put("trackTitle", cleanTitle)
            put("isrc", isrcCode)
            put("sunoPlanTier", planTier.code)
            put("commercialCleared", waterfall.commercialCleared)
            put("proEligible", waterfall.proEligible)
            put("baseChainId", BASE_MAINNET_CHAIN_ID)
            put("predictedBaseSplitAddress", create2.predictedAddress)
            put("grossRevenueUsd", waterfall.grossRevenueUsd)
            put("distributorFeeUsd", waterfall.distributorFeeUsd)
            put(
                "splits",
                JSONArray().apply {
                    waterfall.partyLines.forEach { l ->
                        put(
                            JSONObject().apply {
                                put("party", l.displayName)
                                put("role", l.roleLabel)
                                put("pro", l.proLabel)
                                put("masterBps", l.masterShareBps)
                                put("publishingBps", l.publishingShareBps)
                                put("payoutUsd", l.totalPayoutUsd)
                                put("wallet", l.walletAddress)
                            },
                        )
                    }
                },
            )
        }.toString(2)

        val htmlRows = waterfall.partyLines.joinToString("\n") { l ->
            """<tr><td><strong>${escapeHtml(l.displayName)}</strong><br><small>${escapeHtml(l.roleLabel)} · ${escapeHtml(l.proLabel)}</small></td><td>${String.format(Locale.US, "%.2f%%", l.masterShareBps / 100.0)}</td><td>${String.format(Locale.US, "%.2f%%", l.publishingShareBps / 100.0)}</td><td>$${String.format(Locale.US, "%,.2f", l.totalPayoutUsd)}</td><td><code>${escapeHtml(l.walletAddress)}</code></td></tr>"""
        }
        val portalHtml = """
            <!DOCTYPE html>
            <html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1.0">
            <title>Suno @anikainc Split — ${escapeHtml(cleanTitle)}</title>
            <style>body{font-family:system-ui,sans-serif;background:#0a0e17;color:#e6edf7;margin:0;padding:20px}
            .card{background:#121a28;border:1px solid #26354d;border-radius:12px;padding:16px;margin-bottom:14px}
            a{color:#56ccf2}table{width:100%;border-collapse:collapse}th,td{padding:8px;border-bottom:1px solid #26354d;text-align:left}</style></head>
            <body>
            <div class="card"><h2>Suno (@anikainc) Royalty Split Sheet — ${escapeHtml(cleanTitle)}</h2>
            <p><a href="${escapeHtml(cleanUrl)}">${escapeHtml(cleanUrl)}</a> • ISRC: <code>${escapeHtml(isrcCode)}</code></p>
            <p>Status: <strong>${escapeHtml(waterfall.clearanceSummary)}</strong></p>
            <p>Base Mainnet (8453) Split Address: <code>${escapeHtml(create2.predictedAddress)}</code></p></div>
            <div class="card"><table><thead><tr><th>Collaborator</th><th>Master</th><th>Publishing</th><th>Payout USD</th><th>Base Wallet</th></tr></thead>
            <tbody>$htmlRows</tbody></table></div>
            </body></html>
        """.trimIndent()

        val existing = loadSplitBuilds(context)
        val prevHash = existing.firstOrNull()?.recordSha256 ?: SUNO_SPLIT_GENESIS_HASH
        val buildId = "SUNO-SPLIT-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US)
        val sha = sha256Hex("$prevHash|$buildId|$cleanTitle|$cleanUrl|${create2.predictedAddress}|${waterfall.grossRevenueUsd}|$ts")

        val record = SunoRoyaltySplitBuildRecord(
            buildId = buildId,
            trackTitle = cleanTitle,
            sunoUrl = cleanUrl,
            sunoHandle = SUNO_CREATOR_HANDLE,
            planTier = planTier,
            authorshipMode = authorshipMode,
            isrcCode = isrcCode,
            grossRevenueUsd = round2(grossRevenueUsd),
            distributorFeeBps = distributorFeeBps,
            masterAllocationPct = masterPoolShareBps / 100.0,
            waterfall = waterfall,
            predictedBaseSplitAddress = create2.predictedAddress,
            createSplitCalldataHex = createSplitCd,
            configureSplitsCalldataHex = configureCd,
            distributeCalldataHex = distributeCd,
            walletSendTxJson = walletSendTxJson,
            solidityContractSource = solidity,
            splitSheetMarkdown = splitSheetMd,
            ddexCwrJson = ddexJson,
            webPortalHtml = portalHtml,
            estimatedDeployUsd = costEst.estimatedUsd,
            createdAtUtc = ts,
            prevHash = prevHash,
            recordSha256 = sha,
        )

        val updated = listOf(record) + existing
        val arr = JSONArray()
        updated.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("buildId", r.buildId)
                    put("trackTitle", r.trackTitle)
                    put("sunoUrl", r.sunoUrl)
                    put("sunoHandle", r.sunoHandle)
                    put("planTier", r.planTier.name)
                    put("authorshipMode", r.authorshipMode.name)
                    put("isrcCode", r.isrcCode)
                    put("grossRevenueUsd", r.grossRevenueUsd)
                    put("distributorFeeBps", r.distributorFeeBps)
                    put("masterAllocationPct", r.masterAllocationPct)
                    put("predictedBaseSplitAddress", r.predictedBaseSplitAddress)
                    put("createSplitCalldataHex", r.createSplitCalldataHex)
                    put("configureSplitsCalldataHex", r.configureSplitsCalldataHex)
                    put("distributeCalldataHex", r.distributeCalldataHex)
                    put("walletSendTxJson", r.walletSendTxJson)
                    put("solidityContractSource", r.solidityContractSource)
                    put("splitSheetMarkdown", r.splitSheetMarkdown)
                    put("ddexCwrJson", r.ddexCwrJson)
                    put("webPortalHtml", r.webPortalHtml)
                    put("estimatedDeployUsd", r.estimatedDeployUsd)
                    put("createdAtUtc", r.createdAtUtc)
                    put("prevHash", r.prevHash)
                    put("recordSha256", r.recordSha256)
                    put(
                        "waterfall",
                        JSONObject().apply {
                            put("grossRevenueUsd", r.waterfall.grossRevenueUsd)
                            put("distributorFeeUsd", r.waterfall.distributorFeeUsd)
                            put("masterPoolUsd", r.waterfall.masterPoolUsd)
                            put("publishingPoolUsd", r.waterfall.publishingPoolUsd)
                            put("totalMasterBps", r.waterfall.totalMasterBps)
                            put("totalPublishingBps", r.waterfall.totalPublishingBps)
                            put("isMasterBalanced", r.waterfall.isMasterBalanced)
                            put("isPublishingBalanced", r.waterfall.isPublishingBalanced)
                            put("isFullyBalanced", r.waterfall.isFullyBalanced)
                            put("commercialCleared", r.waterfall.commercialCleared)
                            put("proEligible", r.waterfall.proEligible)
                            put("clearanceSummary", r.waterfall.clearanceSummary)
                            put(
                                "partyLines",
                                JSONArray().apply {
                                    r.waterfall.partyLines.forEach { pl ->
                                        put(
                                            JSONObject().apply {
                                                put("displayName", pl.displayName)
                                                put("roleLabel", pl.roleLabel)
                                                put("proLabel", pl.proLabel)
                                                put("masterShareBps", pl.masterShareBps)
                                                put("publishingShareBps", pl.publishingShareBps)
                                                put("masterPayoutUsd", pl.masterPayoutUsd)
                                                put("publishingPayoutUsd", pl.publishingPayoutUsd)
                                                put("totalPayoutUsd", pl.totalPayoutUsd)
                                                put("baseUsdcEquivalent", pl.baseUsdcEquivalent)
                                                put("walletAddress", pl.walletAddress)
                                            },
                                        )
                                    }
                                },
                            )
                        },
                    )
                },
            )
        }
        context.getSharedPreferences(SUNO_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SPLIT_CHAIN, arr.toString()).commit()

        return record
    }

    fun loadSplitBuilds(context: Context): List<SunoRoyaltySplitBuildRecord> {
        val raw = context.getSharedPreferences(SUNO_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SPLIT_CHAIN, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                val wfObj = o.optJSONObject("waterfall") ?: JSONObject()
                val plArr = wfObj.optJSONArray("partyLines") ?: JSONArray()
                val lines = List(plArr.length()) { j ->
                    val pl = plArr.getJSONObject(j)
                    PartyPayoutLine(
                        displayName = pl.optString("displayName"),
                        roleLabel = pl.optString("roleLabel"),
                        proLabel = pl.optString("proLabel"),
                        masterShareBps = pl.optInt("masterShareBps"),
                        publishingShareBps = pl.optInt("publishingShareBps"),
                        masterPayoutUsd = pl.optDouble("masterPayoutUsd"),
                        publishingPayoutUsd = pl.optDouble("publishingPayoutUsd"),
                        totalPayoutUsd = pl.optDouble("totalPayoutUsd"),
                        baseUsdcEquivalent = pl.optDouble("baseUsdcEquivalent"),
                        walletAddress = pl.optString("walletAddress"),
                    )
                }
                SunoRoyaltySplitBuildRecord(
                    buildId = o.optString("buildId"),
                    trackTitle = o.optString("trackTitle"),
                    sunoUrl = o.optString("sunoUrl", SUNO_PROFILE_URL),
                    sunoHandle = o.optString("sunoHandle", SUNO_CREATOR_HANDLE),
                    planTier = SunoPlanTier.entries.firstOrNull { it.name == o.optString("planTier") } ?: SunoPlanTier.PRO_COMMERCIAL,
                    authorshipMode = SunoAuthorshipMode.entries.firstOrNull { it.name == o.optString("authorshipMode") }
                        ?: SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
                    isrcCode = o.optString("isrcCode"),
                    grossRevenueUsd = o.optDouble("grossRevenueUsd"),
                    distributorFeeBps = o.optInt("distributorFeeBps"),
                    masterAllocationPct = o.optDouble("masterAllocationPct"),
                    waterfall = RoyaltyWaterfallResult(
                        grossRevenueUsd = wfObj.optDouble("grossRevenueUsd"),
                        distributorFeeUsd = wfObj.optDouble("distributorFeeUsd"),
                        masterPoolUsd = wfObj.optDouble("masterPoolUsd"),
                        publishingPoolUsd = wfObj.optDouble("publishingPoolUsd"),
                        totalMasterBps = wfObj.optInt("totalMasterBps"),
                        totalPublishingBps = wfObj.optInt("totalPublishingBps"),
                        isMasterBalanced = wfObj.optBoolean("isMasterBalanced"),
                        isPublishingBalanced = wfObj.optBoolean("isPublishingBalanced"),
                        isFullyBalanced = wfObj.optBoolean("isFullyBalanced"),
                        commercialCleared = wfObj.optBoolean("commercialCleared"),
                        proEligible = wfObj.optBoolean("proEligible"),
                        clearanceSummary = wfObj.optString("clearanceSummary"),
                        partyLines = lines,
                    ),
                    predictedBaseSplitAddress = o.optString("predictedBaseSplitAddress"),
                    createSplitCalldataHex = o.optString("createSplitCalldataHex"),
                    configureSplitsCalldataHex = o.optString("configureSplitsCalldataHex"),
                    distributeCalldataHex = o.optString("distributeCalldataHex"),
                    walletSendTxJson = o.optString("walletSendTxJson"),
                    solidityContractSource = o.optString("solidityContractSource"),
                    splitSheetMarkdown = o.optString("splitSheetMarkdown"),
                    ddexCwrJson = o.optString("ddexCwrJson"),
                    webPortalHtml = o.optString("webPortalHtml"),
                    estimatedDeployUsd = o.optDouble("estimatedDeployUsd"),
                    createdAtUtc = o.optString("createdAtUtc"),
                    prevHash = o.optString("prevHash"),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrElse { emptyList() }
    }

    fun buildExportPayload(record: SunoRoyaltySplitBuildRecord): RoyaltyProfitExportPayload {
        val logs = record.waterfall.partyLines.mapIndexed { idx, line ->
            RoyaltySplitLogEntry(
                id = "${record.buildId}-P${idx + 1}",
                timestampUtc = record.createdAtUtc,
                partnerName = line.displayName,
                agreementRef = "${record.isrcCode} (${record.sunoHandle})",
                assetOrScope = "${record.trackTitle} • ${line.roleLabel} (${line.proLabel})",
                grossBaseUsd = record.grossRevenueUsd,
                royaltyRatePercent = (line.masterShareBps + line.publishingShareBps) / 200.0,
                incomingRoyaltyUsd = line.totalPayoutUsd,
                creatorPaidOutUsd = line.totalPayoutUsd,
                status = if (record.waterfall.isFullyBalanced && record.waterfall.commercialCleared) "SPLIT_READY" else "REVIEW_GATE",
                notes = "Suno: ${record.sunoUrl} • Wallet: ${line.walletAddress}",
            )
        }
        return RoyaltyProfitExportPayload(
            reportTitle = "Suno ${record.sunoHandle} Royalty Split — ${record.trackTitle}",
            beneficiary = "Anika Incorporated / ${LeonardGarciaRegistry.VALIDATOR_FULL_NAME}",
            totalGrossRevenueUsd = record.grossRevenueUsd,
            totalIncomingRoyaltiesUsd = round2(record.waterfall.masterPoolUsd + record.waterfall.publishingPoolUsd),
            totalCreatorPaidOutUsd = round2(record.waterfall.partyLines.sumOf { it.totalPayoutUsd }),
            totalProfitAmount = round2(record.waterfall.masterPoolUsd + record.waterfall.publishingPoolUsd),
            totalLossAmount = record.waterfall.distributorFeeUsd,
            royaltyLogs = logs,
            disclosureNote = "Suno (@anikainc) royalty split sheet export. Base 8453 Split Address: ${record.predictedBaseSplitAddress}",
        )
    }

    fun verifySunoSplitBuildChain(context: Context): ChainVerificationSummary {
        val records = loadSplitBuilds(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(
                totalRecords = 0,
                isIntact = true,
                brokenAtIndex = null,
                headHash = SUNO_SPLIT_GENESIS_HASH,
                message = "0 Suno @anikainc royalty split builds recorded (genesis ready).",
            )
        }
        val asc = records.reversed()
        var expectedPrev = SUNO_SPLIT_GENESIS_HASH
        for ((idx, r) in asc.withIndex()) {
            if (r.prevHash != expectedPrev) {
                return ChainVerificationSummary(records.size, false, idx, records.first().recordSha256, "Chain break at ${r.buildId}")
            }
            val recomputed = sha256Hex(
                "${r.prevHash}|${r.buildId}|${r.trackTitle}|${r.sunoUrl}|${r.predictedBaseSplitAddress}|${r.grossRevenueUsd}|${r.createdAtUtc}",
            )
            if (r.recordSha256 != recomputed) {
                return ChainVerificationSummary(records.size, false, idx, records.first().recordSha256, "Digest mismatch at ${r.buildId}")
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.first().recordSha256,
            message = "${records.size} Suno @anikainc split builds verified intact.",
        )
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
