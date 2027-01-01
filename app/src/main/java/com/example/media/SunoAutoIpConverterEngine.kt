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
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val AUTO_IP_PREFS = "anika_suno_auto_ip_v1"
private const val KEY_IP_ASSETS_CHAIN = "suno_auto_ip_assets_chain_json"

const val SUNO_AUTO_IP_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class IpReturnClassification(val label: String) {
    FULL_COMMERCIAL_AND_HYBRID_IP("Full Commercial Assignment + Hybrid USCO PA/SR Eligible"),
    COMMERCIAL_ASSIGNMENT_UCC_CER("Suno Commercial Assignment + UCC Art. 12 CER Control"),
    BLOCKED_FREE_TIER_NO_IP_ASSIGNMENT("Blocked: Suno Free Tier (Upgrade & Regenerate on Pro/Premier)"),
}

data class SunoAutoIpConversionInput(
    val track: SunoCatalogTrackSpec,
    val creatorFullName: String = LeonardGarciaRegistry.VALIDATOR_FULL_NAME,
    val creatorWalletAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    val creatorIpiOrPro: String = "ASCAP / IPI-ANIKA-001",
    val humanLyricsNotes: String = "Original human-written lyrics, topline vocal melody, and 432/528 Hz DAW arrangement by Leonard Garcia / Anika Inc.",
    val humanVocalOrDawNotes: String = "Vocal tracking, stem editing, dynamic mastering, and sequence curation performed in Anika Sound Lab.",
    val secondaryRoyaltyBps: Int = 1000, // 10.00% ERC-2981 secondary sale royalty returned to creator
    val valuationUsd: Double = 25_000.0,
)

data class SunoCreatorIpAssetRecord(
    val ipAssetId: String,
    val trackId: String,
    val songTitle: String,
    val sunoUrl: String,
    val sunoHandle: String,
    val isrcCode: String,
    val bpm: Int,
    val tuningHz: Int,
    val creatorFullName: String,
    val creatorWalletAddress: String,
    val creatorIpiOrPro: String,
    val planTier: SunoPlanTier,
    val authorshipMode: SunoAuthorshipMode,
    val classification: IpReturnClassification,
    val commercialCleared: Boolean,
    val copyrightFormTarget: String,
    val uscoReadinessScore: Int,
    val contentFingerprintSha256: String,
    val uccArticle12CerId: String,
    val cerControlDigestSha256: String,
    val secondaryRoyaltyBps: Int,
    val estimatedValuationUsd: Double,
    val predictedBaseIpContractAddress: String,
    val tokenMetadataUri: String,
    val mintIpAssetCalldataHex: String,
    val setRoyaltyCalldataHex: String,
    val walletSendTxJson: String,
    val erc721MetadataJson: String,
    val c2paProvenanceManifestJson: String,
    val uscoFilingDisclosureText: String,
    val creatorIpCertificateMarkdown: String,
    val createdAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

data class SunoAutoIpBatchResult(
    val syncOutcome: SunoLiveSyncResult?,
    val newlyConvertedAssets: List<SunoCreatorIpAssetRecord>,
    val skippedTrackTitles: List<String>,
    val totalReturnedIpAssets: Int,
    val batchSummary: String,
)

object SunoAutoIpConverterEngine {

    const val NOTICE =
        "Automated Suno-to-IP Creator Pipeline: converts every cleared song from https://suno.com/@anikainc " +
            "into a verifiable Creator IP Asset — binding SHA-256 content fingerprints, C2PA audio provenance, " +
            "UCC Article 12 Controllable Electronic Record (CER) control, USCO eCO Form PA/SR AI disclosures, and Base 8453 ERC-721/ERC-2981 mint calldata."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    /**
     * Converts a single Suno track into a structured Creator IP Asset and persists it to the immutable SHA-256 IP chain.
     */
    fun convertSongToCreatorIp(
        context: Context,
        input: SunoAutoIpConversionInput,
    ): SunoCreatorIpAssetRecord {
        val track = input.track
        val ts = nowIso()
        val cleanTitle = track.title.trim().ifBlank { "Untitled @anikainc Song" }
        val cleanUrl = SunoProfileAndRoyaltySplitEngine.normalizeSunoUrl(track.sunoUrl)
        val safeWallet = BaseIpRoyaltyContractEngine.normalizeAddress(input.creatorWalletAddress)
        val safeBps = input.secondaryRoyaltyBps.coerceIn(0, 2500)
        val cleanCreator = input.creatorFullName.trim().ifBlank { LeonardGarciaRegistry.VALIDATOR_FULL_NAME }

        val commercialCleared = track.planTier.commercialRightsGranted
        val classification = when {
            !commercialCleared -> IpReturnClassification.BLOCKED_FREE_TIER_NO_IP_ASSIGNMENT
            track.authorshipMode.proEligible -> IpReturnClassification.FULL_COMMERCIAL_AND_HYBRID_IP
            else -> IpReturnClassification.COMMERCIAL_ASSIGNMENT_UCC_CER
        }

        val hasHumanLyrics = input.humanLyricsNotes.trim().length >= 12
        val hasHumanDaw = input.humanVocalOrDawNotes.trim().length >= 12
        val uscoScore = when {
            !commercialCleared -> 15
            track.authorshipMode == SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS && hasHumanLyrics && hasHumanDaw -> 96
            track.authorshipMode.proEligible -> 84
            else -> 42
        }

        val copyrightForm = when {
            !commercialCleared -> "INELIGIBLE — Free Tier Lacks Commercial Assignment"
            track.authorshipMode == SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS ->
                "eCO Form SR + Form PA (Combined Single Claimant: Sound Recording & Lyrics/Melody)"
            track.authorshipMode == SunoAuthorshipMode.HYBRID_HUMAN_ARRANGEMENT_STAGING ->
                "eCO Form SR (Compilation, Editing, Mastering & Human Arrangement Claim)"
            else -> "UCC Article 12 Commercial CER Only (Prompt-Only Output Not Registrable under USCO)"
        }

        // Real cryptographic fingerprint + UCC Art. 12 CER ID
        val contentFingerprint = sha256Hex(
            "SUNO_MASTER_IP|${track.trackId}|$cleanTitle|$cleanUrl|${track.isrcCode}|${track.bpm}bpm|${track.tuningHz}hz|$cleanCreator|${input.humanLyricsNotes}",
        )
        val cerId = "CER-8453-" + contentFingerprint.take(12).uppercase(Locale.US)
        val cerControlDigest = sha256Hex(
            "UCC_ART_12_CONTROL|$cerId|$safeWallet|$cleanCreator|$contentFingerprint|$ts",
        )

        val ipAssetId = "ANIKA-IP-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US)
        val predictedContract = BaseIpRoyaltyContractEngine.predictCreate2Address(
            deployerAddress = safeWallet,
            saltLabelOrHex = "anika-ip-deed-${track.trackId}-$cleanTitle",
            initCodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
        ).predictedAddress

        val metadataUri = "ipfs://anika-ip/${contentFingerprint.take(32)}/${cleanTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-")}.json"
        val mintCalldata = BaseIpRoyaltyContractEngine.encodeMintIpAssetCalldata(
            recipient = safeWallet,
            metadataUri = metadataUri,
            royaltyBps = safeBps,
        )
        val royaltyCalldata = BaseIpRoyaltyContractEngine.encodeSetDefaultRoyaltyCalldata(
            receiver = safeWallet,
            feeNumeratorBps = safeBps,
        )
        val sendTxJson = BaseIpRoyaltyContractEngine.buildWalletSendTxPayload(
            fromAddress = safeWallet,
            toAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            dataHex = mintCalldata,
        )

        val c2paJson = JSONObject().apply {
            put("schema", "anika.c2pa.audio.provenance.v1")
            put("ipAssetId", ipAssetId)
            put("claimGenerator", "Anika Suno-to-IP Creator Pipeline")
            put("title", cleanTitle)
            put("sourceUrl", cleanUrl)
            put("isrc", track.isrcCode)
            put("contentFingerprintSha256", contentFingerprint)
            put(
                "actions",
                JSONArray().apply {
                    put(
                        JSONObject().apply {
                            put("action", "c2pa.created")
                            put("softwareAgent", "Suno ${track.planTier.code} (${track.creatorHandle})")
                            put("digitalSourceType", if (track.authorshipMode.proEligible) "compositeWithTrainedAlgorithmicMedia" else "trainedAlgorithmicMedia")
                        },
                    )
                    put(
                        JSONObject().apply {
                            put("action", "c2pa.edited")
                            put("description", input.humanLyricsNotes)
                        },
                    )
                    put(
                        JSONObject().apply {
                            put("action", "c2pa.mastered")
                            put("description", "${track.tuningHz} Hz / ${track.bpm} BPM — ${input.humanVocalOrDawNotes}")
                        },
                    )
                },
            )
            put("uccArticle12CerId", cerId)
            put("uccArticle12ControlDigest", cerControlDigest)
        }.toString(2)

        val erc721Json = JSONObject().apply {
            put("name", "$cleanTitle — Creator IP Deed ($ipAssetId)")
            put("description", "Creator-owned Music IP Asset converted from Suno (${track.creatorHandle}). Controlled under UCC Article 12 CER & Base Mainnet (8453).")
            put("external_url", cleanUrl)
            put("animation_url", cleanUrl)
            put(
                "attributes",
                JSONArray().apply {
                    fun attr(trait: String, value: Any) {
                        put(JSONObject().apply { put("trait_type", trait); put("value", value) })
                    }
                    attr("Creator Owner", cleanCreator)
                    attr("Creator Wallet", safeWallet)
                    attr("ISRC", track.isrcCode)
                    attr("Suno Plan", track.planTier.label)
                    attr("Authorship Mode", track.authorshipMode.label)
                    attr("BPM", track.bpm)
                    attr("Tuning Hz", track.tuningHz)
                    attr("ERC-2981 Royalty Bps", safeBps)
                    attr("UCC Article 12 CER", cerId)
                    attr("SHA-256 Fingerprint", contentFingerprint)
                },
            )
        }.toString(2)

        val uscoDisclosure = buildString {
            appendLine("=== U.S. COPYRIGHT OFFICE (eCO) DISCLOSURE & LIMITATION OF CLAIM ===")
            appendLine("Work Title: $cleanTitle (ISRC: ${track.isrcCode})")
            appendLine("Claimant / Creator: $cleanCreator ($safeWallet) | PRO/IPI: ${input.creatorIpiOrPro}")
            appendLine("Recommended Filing: $copyrightForm")
            appendLine("Author Created (Human Authorship Claimed):")
            if (track.authorshipMode.proEligible) {
                appendLine("  ${input.humanLyricsNotes.trim()}")
                appendLine("  ${input.humanVocalOrDawNotes.trim()}")
            } else {
                appendLine("  Selection, prompting, and mastering review only (insufficient standalone human authorship for Form PA/SR).")
            }
            appendLine("Material Excluded / Limitation of Claim (Disclaimed AI Output):")
            appendLine("  Unmodified AI-generated instrumental stems and machine-synthesized background audio output produced via Suno (${track.planTier.code}).")
            appendLine("Chain of Custody Evidence Hash: $contentFingerprint")
        }

        val certificateMd = buildString {
            appendLine("# CREATOR IP OWNERSHIP & RETURN CERTIFICATE — $ipAssetId")
            appendLine("- **Returned To Creator:** $cleanCreator (`$safeWallet`)")
            appendLine("- **Song Title:** $cleanTitle")
            appendLine("- **Suno Source:** $cleanUrl (${track.creatorHandle})")
            appendLine("- **ISRC / Specs:** ${track.isrcCode} | ${track.tuningHz} Hz | ${track.bpm} BPM")
            appendLine("- **Commercial Assignment:** ${if (commercialCleared) "CLEARED (${track.planTier.label})" else "BLOCKED (Free Tier)"}")
            appendLine("- **Classification:** ${classification.label} (USCO Readiness: $uscoScore/100)")
            appendLine("- **SHA-256 Audio/Metadata Fingerprint:** `$contentFingerprint`")
            appendLine("- **UCC Article 12 CER ID & Control Digest:** `$cerId` / `$cerControlDigest`")
            appendLine("- **Base Mainnet (Chain ID $BASE_MAINNET_CHAIN_ID) IP Deed Address:** `$predictedContract`")
            appendLine("- **ERC-2981 Creator Secondary Royalty:** ${safeBps / 100.0}% (`$safeWallet`)")
            appendLine("- **Metadata URI:** `$metadataUri`")
            appendLine()
            appendLine(uscoDisclosure)
        }

        val existing = loadCreatorIpAssets(context)
        val prevHash = existing.firstOrNull()?.recordSha256 ?: SUNO_AUTO_IP_GENESIS_HASH
        val sha = sha256Hex(
            "$prevHash|$ipAssetId|${track.trackId}|$cleanTitle|$safeWallet|$contentFingerprint|$cerControlDigest|$ts",
        )

        val record = SunoCreatorIpAssetRecord(
            ipAssetId = ipAssetId,
            trackId = track.trackId,
            songTitle = cleanTitle,
            sunoUrl = cleanUrl,
            sunoHandle = track.creatorHandle,
            isrcCode = track.isrcCode,
            bpm = track.bpm,
            tuningHz = track.tuningHz,
            creatorFullName = cleanCreator,
            creatorWalletAddress = safeWallet,
            creatorIpiOrPro = input.creatorIpiOrPro,
            planTier = track.planTier,
            authorshipMode = track.authorshipMode,
            classification = classification,
            commercialCleared = commercialCleared,
            copyrightFormTarget = copyrightForm,
            uscoReadinessScore = uscoScore,
            contentFingerprintSha256 = contentFingerprint,
            uccArticle12CerId = cerId,
            cerControlDigestSha256 = cerControlDigest,
            secondaryRoyaltyBps = safeBps,
            estimatedValuationUsd = input.valuationUsd.coerceAtLeast(0.0),
            predictedBaseIpContractAddress = predictedContract,
            tokenMetadataUri = metadataUri,
            mintIpAssetCalldataHex = mintCalldata,
            setRoyaltyCalldataHex = royaltyCalldata,
            walletSendTxJson = sendTxJson,
            erc721MetadataJson = erc721Json,
            c2paProvenanceManifestJson = c2paJson,
            uscoFilingDisclosureText = uscoDisclosure,
            creatorIpCertificateMarkdown = certificateMd,
            createdAtUtc = ts,
            prevHash = prevHash,
            recordSha256 = sha,
        )

        persistAssets(context, listOf(record) + existing)
        return record
    }

    /**
     * Automatically syncs `https://suno.com/@anikainc` (when reachable) and converts every unconverted song
     * into a verifiable Creator IP Asset, returning the full batch summary and created records.
     */
    suspend fun syncAndAutoConvertCatalogToCreatorIp(
        context: Context,
        targetUrl: String = SunoProfileAndRoyaltySplitEngine.SUNO_PROFILE_URL,
        transport: ConnectionHttpTransport = OkHttpConnectionTransport(),
        creatorFullName: String = LeonardGarciaRegistry.VALIDATOR_FULL_NAME,
        creatorWalletAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        creatorIpiOrPro: String = "ASCAP / IPI-ANIKA-001",
        secondaryRoyaltyBps: Int = 1000,
    ): SunoAutoIpBatchResult {
        val syncOutcome = runCatching {
            SunoProfileAndRoyaltySplitEngine.fetchLiveSunoProfileOrSong(
                context = context,
                targetUrl = targetUrl,
                transport = transport,
            )
        }.getOrNull()

        val allTracks = SunoProfileAndRoyaltySplitEngine.loadCatalogTracks(context)
        val existingAssets = loadCreatorIpAssets(context)
        val alreadyConvertedTrackIds = existingAssets.map { it.trackId }.toSet()

        val newlyConverted = mutableListOf<SunoCreatorIpAssetRecord>()
        val skipped = mutableListOf<String>()

        for (track in allTracks) {
            if (alreadyConvertedTrackIds.contains(track.trackId)) {
                skipped.add("${track.title} (already IP)")
                continue
            }
            val rec = convertSongToCreatorIp(
                context = context,
                input = SunoAutoIpConversionInput(
                    track = track,
                    creatorFullName = creatorFullName,
                    creatorWalletAddress = creatorWalletAddress,
                    creatorIpiOrPro = creatorIpiOrPro,
                    secondaryRoyaltyBps = secondaryRoyaltyBps,
                ),
            )
            newlyConverted.add(rec)
        }

        val totalAfter = loadCreatorIpAssets(context).size
        val summary = "Auto Suno-to-IP returned ${newlyConverted.size} new Creator IP Asset(s) (${skipped.size} already owned; total IP portfolio=$totalAfter)."
        return SunoAutoIpBatchResult(
            syncOutcome = syncOutcome,
            newlyConvertedAssets = newlyConverted,
            skippedTrackTitles = skipped,
            totalReturnedIpAssets = totalAfter,
            batchSummary = summary,
        )
    }

    fun loadCreatorIpAssets(context: Context): List<SunoCreatorIpAssetRecord> {
        val raw = context.getSharedPreferences(AUTO_IP_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_IP_ASSETS_CHAIN, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                SunoCreatorIpAssetRecord(
                    ipAssetId = o.optString("ipAssetId"),
                    trackId = o.optString("trackId"),
                    songTitle = o.optString("songTitle"),
                    sunoUrl = o.optString("sunoUrl", SunoProfileAndRoyaltySplitEngine.SUNO_PROFILE_URL),
                    sunoHandle = o.optString("sunoHandle", SunoProfileAndRoyaltySplitEngine.SUNO_CREATOR_HANDLE),
                    isrcCode = o.optString("isrcCode"),
                    bpm = o.optInt("bpm", 94),
                    tuningHz = o.optInt("tuningHz", 432),
                    creatorFullName = o.optString("creatorFullName", LeonardGarciaRegistry.VALIDATOR_FULL_NAME),
                    creatorWalletAddress = o.optString("creatorWalletAddress", LeonardGarciaRegistry.VALIDATOR_ADDRESS),
                    creatorIpiOrPro = o.optString("creatorIpiOrPro"),
                    planTier = SunoPlanTier.entries.firstOrNull { it.name == o.optString("planTier") } ?: SunoPlanTier.PRO_COMMERCIAL,
                    authorshipMode = SunoAuthorshipMode.entries.firstOrNull { it.name == o.optString("authorshipMode") }
                        ?: SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
                    classification = IpReturnClassification.entries.firstOrNull { it.name == o.optString("classification") }
                        ?: IpReturnClassification.COMMERCIAL_ASSIGNMENT_UCC_CER,
                    commercialCleared = o.optBoolean("commercialCleared"),
                    copyrightFormTarget = o.optString("copyrightFormTarget"),
                    uscoReadinessScore = o.optInt("uscoReadinessScore", 85),
                    contentFingerprintSha256 = o.optString("contentFingerprintSha256"),
                    uccArticle12CerId = o.optString("uccArticle12CerId"),
                    cerControlDigestSha256 = o.optString("cerControlDigestSha256"),
                    secondaryRoyaltyBps = o.optInt("secondaryRoyaltyBps", 1000),
                    estimatedValuationUsd = o.optDouble("estimatedValuationUsd", 25_000.0),
                    predictedBaseIpContractAddress = o.optString("predictedBaseIpContractAddress"),
                    tokenMetadataUri = o.optString("tokenMetadataUri"),
                    mintIpAssetCalldataHex = o.optString("mintIpAssetCalldataHex"),
                    setRoyaltyCalldataHex = o.optString("setRoyaltyCalldataHex"),
                    walletSendTxJson = o.optString("walletSendTxJson"),
                    erc721MetadataJson = o.optString("erc721MetadataJson"),
                    c2paProvenanceManifestJson = o.optString("c2paProvenanceManifestJson"),
                    uscoFilingDisclosureText = o.optString("uscoFilingDisclosureText"),
                    creatorIpCertificateMarkdown = o.optString("creatorIpCertificateMarkdown"),
                    createdAtUtc = o.optString("createdAtUtc"),
                    prevHash = o.optString("prevHash"),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrElse { emptyList() }
    }

    private fun persistAssets(context: Context, records: List<SunoCreatorIpAssetRecord>) {
        val arr = JSONArray()
        records.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("ipAssetId", r.ipAssetId)
                    put("trackId", r.trackId)
                    put("songTitle", r.songTitle)
                    put("sunoUrl", r.sunoUrl)
                    put("sunoHandle", r.sunoHandle)
                    put("isrcCode", r.isrcCode)
                    put("bpm", r.bpm)
                    put("tuningHz", r.tuningHz)
                    put("creatorFullName", r.creatorFullName)
                    put("creatorWalletAddress", r.creatorWalletAddress)
                    put("creatorIpiOrPro", r.creatorIpiOrPro)
                    put("planTier", r.planTier.name)
                    put("authorshipMode", r.authorshipMode.name)
                    put("classification", r.classification.name)
                    put("commercialCleared", r.commercialCleared)
                    put("copyrightFormTarget", r.copyrightFormTarget)
                    put("uscoReadinessScore", r.uscoReadinessScore)
                    put("contentFingerprintSha256", r.contentFingerprintSha256)
                    put("uccArticle12CerId", r.uccArticle12CerId)
                    put("cerControlDigestSha256", r.cerControlDigestSha256)
                    put("secondaryRoyaltyBps", r.secondaryRoyaltyBps)
                    put("estimatedValuationUsd", r.estimatedValuationUsd)
                    put("predictedBaseIpContractAddress", r.predictedBaseIpContractAddress)
                    put("tokenMetadataUri", r.tokenMetadataUri)
                    put("mintIpAssetCalldataHex", r.mintIpAssetCalldataHex)
                    put("setRoyaltyCalldataHex", r.setRoyaltyCalldataHex)
                    put("walletSendTxJson", r.walletSendTxJson)
                    put("erc721MetadataJson", r.erc721MetadataJson)
                    put("c2paProvenanceManifestJson", r.c2paProvenanceManifestJson)
                    put("uscoFilingDisclosureText", r.uscoFilingDisclosureText)
                    put("creatorIpCertificateMarkdown", r.creatorIpCertificateMarkdown)
                    put("createdAtUtc", r.createdAtUtc)
                    put("prevHash", r.prevHash)
                    put("recordSha256", r.recordSha256)
                },
            )
        }
        context.getSharedPreferences(AUTO_IP_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_IP_ASSETS_CHAIN, arr.toString()).commit()
    }

    fun buildPortfolioExportPayload(context: Context): RoyaltyProfitExportPayload {
        val assets = loadCreatorIpAssets(context)
        val logs = assets.map { asset ->
            RoyaltySplitLogEntry(
                id = asset.ipAssetId,
                timestampUtc = asset.createdAtUtc,
                partnerName = asset.creatorFullName,
                agreementRef = "${asset.isrcCode} • ${asset.uccArticle12CerId}",
                assetOrScope = "${asset.songTitle} (${asset.sunoHandle}) • USCO ${asset.uscoReadinessScore}/100",
                grossBaseUsd = asset.estimatedValuationUsd,
                royaltyRatePercent = asset.secondaryRoyaltyBps / 100.0,
                incomingRoyaltyUsd = asset.estimatedValuationUsd * (asset.secondaryRoyaltyBps / 10_000.0),
                creatorPaidOutUsd = 0.0,
                status = if (asset.commercialCleared) "CREATOR_IP_RETURNED" else "FREE_TIER_BLOCKED",
                notes = "Base 8453: ${asset.predictedBaseIpContractAddress} • SHA: ${asset.contentFingerprintSha256.take(16)}...",
            )
        }
        val totalVal = assets.sumOf { it.estimatedValuationUsd }
        return RoyaltyProfitExportPayload(
            reportTitle = "Suno (@anikainc) Returned Creator IP Asset Portfolio",
            beneficiary = "${LeonardGarciaRegistry.VALIDATOR_FULL_NAME} / Anika Incorporated",
            totalGrossRevenueUsd = totalVal,
            totalIncomingRoyaltiesUsd = logs.sumOf { it.incomingRoyaltyUsd },
            totalProfitAmount = totalVal,
            royaltyLogs = logs,
            disclosureNote = "Creator-returned Suno IP Deeds (UCC Art. 12 CER + Base 8453 ERC-721/2981 + USCO Disclosure).",
        )
    }

    fun verifySunoAutoIpChain(context: Context): ChainVerificationSummary {
        val records = loadCreatorIpAssets(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(
                totalRecords = 0,
                isIntact = true,
                brokenAtIndex = null,
                headHash = SUNO_AUTO_IP_GENESIS_HASH,
                message = "0 Suno Creator IP Assets converted yet (genesis ready).",
            )
        }
        val asc = records.reversed()
        var expectedPrev = SUNO_AUTO_IP_GENESIS_HASH
        for ((idx, r) in asc.withIndex()) {
            if (r.prevHash != expectedPrev) {
                return ChainVerificationSummary(records.size, false, idx, records.first().recordSha256, "Chain break at ${r.ipAssetId}")
            }
            val recomputed = sha256Hex(
                "${r.prevHash}|${r.ipAssetId}|${r.trackId}|${r.songTitle}|${r.creatorWalletAddress}|${r.contentFingerprintSha256}|${r.cerControlDigestSha256}|${r.createdAtUtc}",
            )
            if (r.recordSha256 != recomputed) {
                return ChainVerificationSummary(records.size, false, idx, records.first().recordSha256, "Digest mismatch at ${r.ipAssetId}")
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.first().recordSha256,
            message = "${records.size} Suno Creator IP Assets verified intact.",
        )
    }
}
