package com.example.nexus

import com.example.data.local.MusicAssetDao
import com.example.data.model.MusicArrangementEntity
import com.example.data.model.MusicAssetEntity
import com.example.data.model.MusicContributorCreditEntity
import com.example.data.model.MusicRevisionHistoryEntity
import com.example.data.model.MusicRoyaltyRecordEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

enum class MusicRegistryTab(val title: String) {
    OVERVIEW("Overview & Metadata"),
    ARRANGEMENTS("Lyrics & Arrangements"),
    AUDIO_MASTER("Audio Master & Files"),
    PROVENANCE("Credits, Revisions & Royalties"),
}

data class MusicAssetRegistryUiState(
    val activeTab: MusicRegistryTab = MusicRegistryTab.OVERVIEW,
    val musicAssets: List<MusicAssetEntity> = emptyList(),
    val selectedAssetId: String? = null,
    val arrangements: List<MusicArrangementEntity> = emptyList(),
    val contributorCredits: List<MusicContributorCreditEntity> = emptyList(),
    val revisions: List<MusicRevisionHistoryEntity> = emptyList(),
    val royalties: List<MusicRoyaltyRecordEntity> = emptyList(),
    val exportedJsonPreview: String? = null,
    val lastBannerMessage: String? = null,
    val lastErrorMessage: String? = null,
)

class MusicAssetRegistryEngine(
    private val dao: MusicAssetDao,
) {
    val musicAssetsFlow: Flow<List<MusicAssetEntity>> = dao.observeMusicAssets()
    val arrangementsFlow: Flow<List<MusicArrangementEntity>> = dao.observeAllArrangements()
    val contributorCreditsFlow: Flow<List<MusicContributorCreditEntity>> = dao.observeAllContributorCredits()
    val revisionsFlow: Flow<List<MusicRevisionHistoryEntity>> = dao.observeAllRevisions()
    val royaltiesFlow: Flow<List<MusicRoyaltyRecordEntity>> = dao.observeAllRoyalties()

    suspend fun ensureSeeded() {
        val existing = dao.getMusicAssetsOnce()
        val now = System.currentTimeMillis()
        if (existing.none { it.id == INTEGRATED_ASSET_ID }) {
            // Preserve the original Anika Inc song as its own source catalog entry first
            if (existing.none { it.id == ORIGINAL_SOURCE_ASSET_ID }) {
                val originalDigest = sha256Hex("AnikaInc|OriginalSource|12Verses|432Hz-528Hz")
                dao.upsertMusicAsset(
                    MusicAssetEntity(
                        id = ORIGINAL_SOURCE_ASSET_ID,
                        trackTitle = "Original Anika Inc Source Track",
                        artistCredits = "Anika, Sara",
                        catalogOwner = "Leonard Garcia",
                        organization = "Anika Incorporated",
                        label = "Anika Inc",
                        genre = "Southern Hip-Hop",
                        releaseType = "Single",
                        status = "Preserved Original Source Track",
                        bpm = 92,
                        musicalKey = "F Minor",
                        frequencyReferences = "432 Hz / 528 Hz",
                        productionElements = "808, sub-bass, kick, snare, chopped samples, vocal layers",
                        productionDirection = "Muse / Anika Inc",
                        ipClassification = "Music composition and recording asset",
                        compositionOwnership = "Anika Incorporated / Leonard Garcia (as supplied)",
                        masterRecordingOwnership = "Anika Incorporated (source version preserved)",
                        ownershipChainNote = "Catalog ownership as supplied by the creator; legal registration and chain of title maintained separately.",
                        isrcCode = "Pending Assignment",
                        upcCode = "Pending Assignment",
                        publishingIdentifier = "ANIKA-PUB-SRC-001",
                        coverArtUrl = "https://www.instagram.com/ANIKA_INC_/",
                        musicVideoUrl = "https://suno.com/@anikainc",
                        audioMasterUri = "",
                        audioFormat = "Pending Upload",
                        digitalProvenanceSha256 = originalDigest,
                        blockchainProvenanceRef = null,
                        isBlockchainRecorded = false,
                        isCopyrightRegistered = false,
                        isValuationCertified = false,
                        technologyPositioningSummary = "Independent technology and engineering capability powering self-produced studio masters under Anika Incorporated.",
                        sourceTrackReference = "Original Anika Inc song (12 original Anika verses, Sara hooks, original intro)",
                        integrationSummary = "Preserved verbatim source track — never overwritten by derivative arrangements.",
                        createdAtEpochMs = now - 86_400_000L * 2,
                        updatedAtEpochMs = now - 86_400_000L * 2,
                    )
                )
                dao.upsertArrangement(
                    MusicArrangementEntity(
                        id = "arr-source-anika-original",
                        assetId = ORIGINAL_SOURCE_ASSET_ID,
                        arrangementTitle = "Original Anika Source Arrangement (Preserved)",
                        arrangementType = "SOURCE_ORIGINAL",
                        isSourceOriginal = true,
                        performers = "Anika (Lead), Sara (Hooks)",
                        lyricsText = ORIGINAL_LYRICS_SPEC_SUMMARY,
                        productionNotes = "Preserves all 12 original Anika verses, Sara hooks, and original intro themes: Lamborghini and Cadillac imagery, independent music creation, studio production, financial ambition, engineering and building independently, and 432 Hz / 528 Hz frequency sound design.",
                        versionTag = "v1.0-source",
                        createdAtEpochMs = now - 86_400_000L * 2,
                    )
                )
            }

            val integratedDigest = sha256Hex("AnikaInc|SouthernWestCoastHeavy|Leonard-Anika-Sara-Nevaeh|432Hz-528Hz")
            dao.upsertMusicAsset(
                MusicAssetEntity(
                    id = INTEGRATED_ASSET_ID,
                    trackTitle = "Anika Inc — Southern West Coast Heavy",
                    artistCredits = "Leonard, Anika, Sara, Nevaeh",
                    catalogOwner = "Leonard Garcia",
                    organization = "Anika Incorporated",
                    label = "Anika Inc",
                    genre = "Southern Hip-Hop / West Coast Hip-Hop",
                    releaseType = "Single",
                    status = "Original catalog asset — integration specification",
                    bpm = 96,
                    musicalKey = "G Minor",
                    frequencyReferences = "432 Hz / 528 Hz",
                    productionElements = "808, sub-bass, kick, snare, chopped samples, vocal layers",
                    productionDirection = "Muse / Anika Inc",
                    ipClassification = "Music composition and recording asset",
                    compositionOwnership = "Catalog ownership as supplied by creator (Leonard Garcia / Anika Incorporated)",
                    masterRecordingOwnership = "Anika Incorporated (Master Recording)",
                    ownershipChainNote = "Catalog ownership as supplied by the creator; legal registration and chain of title to be maintained separately.",
                    isrcCode = "Pending Assignment",
                    upcCode = "Pending Assignment",
                    publishingIdentifier = "ANIKA-PUB-SWCH-2026",
                    coverArtUrl = "https://www.instagram.com/ANIKA_INC_/",
                    musicVideoUrl = "https://suno.com/@anikainc",
                    audioMasterUri = "",
                    audioFormat = "Pending Upload (MP3 / WAV supported)",
                    digitalProvenanceSha256 = integratedDigest,
                    blockchainProvenanceRef = null,
                    isBlockchainRecorded = false,
                    isCopyrightRegistered = false,
                    isValuationCertified = false,
                    technologyPositioningSummary = "Built with independent technology, engineering capability, and technical leadership—building the platform, expanding the network, and advancing innovation across studio and cloud infrastructure.",
                    sourceTrackReference = "Original Anika Inc song ($ORIGINAL_SOURCE_ASSET_ID)",
                    integrationSummary = "Leonard / Sara / Nevaeh arrangement paired with original Anika verses",
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now,
                )
            )

            // Store source reference arrangement + integrated derivative arrangement separately
            dao.upsertArrangement(
                MusicArrangementEntity(
                    id = "arr-swch-source-preserved",
                    assetId = INTEGRATED_ASSET_ID,
                    arrangementTitle = "Original Anika Track Reference (Preserved Source)",
                    arrangementType = "SOURCE_ORIGINAL",
                    isSourceOriginal = true,
                    performers = "Anika, Sara",
                    lyricsText = ORIGINAL_LYRICS_SPEC_SUMMARY,
                    productionNotes = "1990s Southern hip-hop foundation with crisp high-register female vocals, Sara melodic hooks, 432 Hz / 528 Hz sound design, Lamborghini & Cadillac imagery, independent creation, and engineering themes. Preserved separately from the integrated cut.",
                    versionTag = "v1.0-original-preserved",
                    createdAtEpochMs = now - 1_000L,
                )
            )

            dao.upsertArrangement(
                MusicArrangementEntity(
                    id = "arr-swch-leonard-sara-nevaeh",
                    assetId = INTEGRATED_ASSET_ID,
                    arrangementTitle = "Leonard / Sara / Nevaeh Integrated Arrangement",
                    arrangementType = "INTEGRATED_ARRANGEMENT",
                    isSourceOriginal = false,
                    performers = "Leonard Garcia, Anika, Sara, Nevaeh",
                    lyricsText = INTEGRATED_ARRANGEMENT_LYRICS,
                    productionNotes = "1990s Southern hip-hop foundation + West Coast low-end production influence, deep sub-bass, booming 808s, hard-hitting kick drums, cracking snares, chopped sample-loop sequencing, fast hard-hitting groove, heavy bass with clear high-frequency vocal separation (432 Hz / 528 Hz).",
                    versionTag = "v2.0-integrated-spec",
                    createdAtEpochMs = now,
                )
            )

            val credits = listOf(
                MusicContributorCreditEntity(
                    id = "cred-leonard-swch",
                    assetId = INTEGRATED_ASSET_ID,
                    contributorName = "Leonard Garcia",
                    roleTitle = "Male Lead Rapper & Catalog Owner",
                    vocalRegisterOrSpecialty = "Deep baritone, cold West Coast delivery",
                    contributionScope = "Composition, Performance, Ownership",
                    royaltySplitPercent = 40.0,
                    creditStatus = "Spec Recorded",
                ),
                MusicContributorCreditEntity(
                    id = "cred-anika-swch",
                    assetId = INTEGRATED_ASSET_ID,
                    contributorName = "Anika",
                    roleTitle = "Female Lead Rapper",
                    vocalRegisterOrSpecialty = "Crisp high-register cadence, Southern hip-hop delivery",
                    contributionScope = "Composition, Source Performance",
                    royaltySplitPercent = 25.0,
                    creditStatus = "Spec Recorded",
                ),
                MusicContributorCreditEntity(
                    id = "cred-sara-swch",
                    assetId = INTEGRATED_ASSET_ID,
                    contributorName = "Sara",
                    roleTitle = "Female Soprano Vocalist",
                    vocalRegisterOrSpecialty = "Melodic hooks, airy harmonies, powerful belts and gang vocals",
                    contributionScope = "Performance, Vocal Layering",
                    royaltySplitPercent = 15.0,
                    creditStatus = "Spec Recorded",
                ),
                MusicContributorCreditEntity(
                    id = "cred-nevaeh-swch",
                    assetId = INTEGRATED_ASSET_ID,
                    contributorName = "Nevaeh",
                    roleTitle = "Female Rapper",
                    vocalRegisterOrSpecialty = "Bright high-mid to soprano register, agile delivery",
                    contributionScope = "Performance, Integrated Verse",
                    royaltySplitPercent = 10.0,
                    creditStatus = "Spec Recorded",
                ),
                MusicContributorCreditEntity(
                    id = "cred-muse-swch",
                    assetId = INTEGRATED_ASSET_ID,
                    contributorName = "Muse",
                    roleTitle = "Visual & Video Producer",
                    vocalRegisterOrSpecialty = "Music-video production and visual direction",
                    contributionScope = "Visual Direction",
                    royaltySplitPercent = 5.0,
                    creditStatus = "Spec Recorded",
                ),
                MusicContributorCreditEntity(
                    id = "cred-anikainc-swch",
                    assetId = INTEGRATED_ASSET_ID,
                    contributorName = "Anika Inc",
                    roleTitle = "Label, Production & Engineering",
                    vocalRegisterOrSpecialty = "Music production, engineering, independent technology and development",
                    contributionScope = "Master Recording, Engineering, Platform",
                    royaltySplitPercent = 5.0,
                    creditStatus = "Spec Recorded",
                ),
            )
            credits.forEach { dao.upsertContributorCredit(it) }

            dao.insertRevision(
                MusicRevisionHistoryEntity(
                    id = "rev-swch-1",
                    assetId = INTEGRATED_ASSET_ID,
                    versionLabel = "v1.0-spec-intake",
                    changeSummary = "Registered 'Anika Inc — Southern West Coast Heavy' preserving the original Anika source version and adding the Leonard / Sara / Nevaeh integrated arrangement.",
                    author = "Anika Inc Registry",
                    provenanceDigestSha256 = integratedDigest,
                    timestampEpochMs = now,
                )
            )

            dao.insertRoyaltyRecord(
                MusicRoyaltyRecordEntity(
                    id = "roy-swch-0",
                    assetId = INTEGRATED_ASSET_ID,
                    recipientName = "Leonard Garcia / Anika Inc",
                    revenueSource = "Catalog Ledger Baseline (Pending Distribution)",
                    amountUsd = 0.0,
                    payoutStatus = "PENDING_VERIFICATION",
                    txReference = "Not yet distributed or settled",
                    recordedAtEpochMs = now,
                )
            )
        }
    }

    suspend fun attachAudioMaster(
        assetId: String,
        uriString: String,
        format: String,
    ): MusicAssetEntity? {
        val asset = dao.getMusicAssetsOnce().find { it.id == assetId } ?: return null
        val now = System.currentTimeMillis()
        val digest = sha256Hex("${asset.id}|$uriString|$format|$now")
        val updated = asset.copy(
            audioMasterUri = uriString,
            audioFormat = format.uppercase(),
            digitalProvenanceSha256 = digest,
            updatedAtEpochMs = now,
        )
        dao.upsertMusicAsset(updated)
        dao.insertRevision(
            MusicRevisionHistoryEntity(
                id = "rev-${UUID.randomUUID().toString().take(8)}",
                assetId = assetId,
                versionLabel = "master-${format.lowercase()}",
                changeSummary = "Attached $format audio master reference ($uriString)",
                author = "Creator / Anika Studio",
                provenanceDigestSha256 = digest,
                timestampEpochMs = now,
            )
        )
        return updated
    }

    suspend fun updateMetadataFields(
        assetId: String,
        releaseType: String,
        bpm: Int,
        musicalKey: String,
        isrcCode: String,
        upcCode: String,
        publishingIdentifier: String,
        coverArtUrl: String,
        musicVideoUrl: String,
        compositionOwnership: String,
        masterRecordingOwnership: String,
        blockchainRef: String?,
    ): MusicAssetEntity? {
        val asset = dao.getMusicAssetsOnce().find { it.id == assetId } ?: return null
        val now = System.currentTimeMillis()
        val cleanChainRef = blockchainRef?.trim()?.takeIf { it.isNotEmpty() }
        val updated = asset.copy(
            releaseType = releaseType.trim().ifBlank { asset.releaseType },
            bpm = bpm.coerceIn(40, 240),
            musicalKey = musicalKey.trim().ifBlank { asset.musicalKey },
            isrcCode = isrcCode.trim().ifBlank { asset.isrcCode },
            upcCode = upcCode.trim().ifBlank { asset.upcCode },
            publishingIdentifier = publishingIdentifier.trim().ifBlank { asset.publishingIdentifier },
            coverArtUrl = coverArtUrl.trim(),
            musicVideoUrl = musicVideoUrl.trim(),
            compositionOwnership = compositionOwnership.trim().ifBlank { asset.compositionOwnership },
            masterRecordingOwnership = masterRecordingOwnership.trim().ifBlank { asset.masterRecordingOwnership },
            blockchainProvenanceRef = cleanChainRef,
            // Only true if an actual Base tx hash / verified reference format was supplied; never auto-completed silently
            isBlockchainRecorded = false,
            updatedAtEpochMs = now,
        )
        dao.upsertMusicAsset(updated)
        dao.insertRevision(
            MusicRevisionHistoryEntity(
                id = "rev-${UUID.randomUUID().toString().take(8)}",
                assetId = assetId,
                versionLabel = "meta-update",
                changeSummary = "Updated publishing/master metadata (BPM=${updated.bpm}, ISRC=${updated.isrcCode}, Type=${updated.releaseType})",
                author = "Leonard Garcia / Anika Inc",
                provenanceDigestSha256 = sha256Hex("${updated.id}|${updated.isrcCode}|${updated.upcCode}|$now"),
                timestampEpochMs = now,
            )
        )
        return updated
    }

    suspend fun addAlternateArrangement(
        assetId: String,
        title: String,
        performers: String,
        lyricsText: String,
        productionNotes: String,
    ): MusicArrangementEntity {
        val now = System.currentTimeMillis()
        val arrangement = MusicArrangementEntity(
            id = "arr-${UUID.randomUUID().toString().take(8)}",
            assetId = assetId,
            arrangementTitle = title.trim(),
            arrangementType = "ALTERNATE_ARRANGEMENT",
            isSourceOriginal = false, // Original source arrangement can never be overwritten
            performers = performers.trim(),
            lyricsText = lyricsText.trim(),
            productionNotes = productionNotes.trim(),
            versionTag = "v-${now % 10000}",
            createdAtEpochMs = now,
        )
        dao.upsertArrangement(arrangement)
        dao.insertRevision(
            MusicRevisionHistoryEntity(
                id = "rev-${UUID.randomUUID().toString().take(8)}",
                assetId = assetId,
                versionLabel = arrangement.versionTag,
                changeSummary = "Added separate arrangement '${arrangement.arrangementTitle}' (original preserved)",
                author = "Anika Studio",
                provenanceDigestSha256 = sha256Hex("${arrangement.id}|${arrangement.lyricsText}"),
                timestampEpochMs = now,
            )
        )
        return arrangement
    }

    suspend fun recordRoyaltyEntry(
        assetId: String,
        recipientName: String,
        revenueSource: String,
        amountUsd: Double,
        txReference: String,
    ): MusicRoyaltyRecordEntity {
        val now = System.currentTimeMillis()
        val cleanRef = txReference.trim().ifBlank { "Local Ledger Entry (Unsettled)" }
        val record = MusicRoyaltyRecordEntity(
            id = "roy-${UUID.randomUUID().toString().take(8)}",
            assetId = assetId,
            recipientName = recipientName.trim(),
            revenueSource = revenueSource.trim(),
            amountUsd = amountUsd,
            payoutStatus = "RECORDED_LOCAL", // Never marked SETTLED without verified payment confirmation
            txReference = cleanRef,
            recordedAtEpochMs = now,
        )
        dao.insertRoyaltyRecord(record)
        return record
    }

    suspend fun buildExportJson(assetId: String): String? {
        val asset = dao.getMusicAssetsOnce().find { it.id == assetId } ?: return null
        val arrangements = dao.getArrangementsForAssetOnce(assetId)
        val credits = dao.getContributorCreditsForAssetOnce(assetId)
        val revisions = dao.getRevisionsForAssetOnce(assetId)
        val royalties = dao.getRoyaltiesForAssetOnce(assetId)

        return JSONObject().apply {
            put("assetId", asset.id)
            put("trackTitle", asset.trackTitle)
            put("artistCredits", asset.artistCredits)
            put("catalogOwner", asset.catalogOwner)
            put("organization", asset.organization)
            put("label", asset.label)
            put("genre", asset.genre)
            put("releaseType", asset.releaseType)
            put("status", asset.status)
            put("bpm", asset.bpm)
            put("musicalKey", asset.musicalKey)
            put("frequencyReferences", asset.frequencyReferences)
            put("productionElements", asset.productionElements)
            put("productionDirection", asset.productionDirection)
            put("ipClassification", asset.ipClassification)
            put("compositionOwnership", asset.compositionOwnership)
            put("masterRecordingOwnership", asset.masterRecordingOwnership)
            put("ownershipChainNote", asset.ownershipChainNote)
            put("isrcCode", asset.isrcCode)
            put("upcCode", asset.upcCode)
            put("publishingIdentifier", asset.publishingIdentifier)
            put("coverArtUrl", asset.coverArtUrl)
            put("musicVideoUrl", asset.musicVideoUrl)
            put("audioMasterUri", asset.audioMasterUri)
            put("audioFormat", asset.audioFormat)
            put("digitalProvenanceSha256", asset.digitalProvenanceSha256)
            put("blockchainProvenanceRef", asset.blockchainProvenanceRef ?: JSONObject.NULL)
            put("isBlockchainRecorded", asset.isBlockchainRecorded)
            put("isCopyrightRegistered", asset.isCopyrightRegistered)
            put("isValuationCertified", asset.isValuationCertified)
            put("technologyPositioningSummary", asset.technologyPositioningSummary)
            put("arrangements", JSONArray().apply {
                arrangements.forEach { arr ->
                    put(
                        JSONObject().apply {
                            put("id", arr.id)
                            put("title", arr.arrangementTitle)
                            put("type", arr.arrangementType)
                            put("isSourceOriginal", arr.isSourceOriginal)
                            put("performers", arr.performers)
                            put("versionTag", arr.versionTag)
                            put("productionNotes", arr.productionNotes)
                            put("lyricsText", arr.lyricsText)
                        }
                    )
                }
            })
            put("contributorCredits", JSONArray().apply {
                credits.forEach { cred ->
                    put(
                        JSONObject().apply {
                            put("contributorName", cred.contributorName)
                            put("roleTitle", cred.roleTitle)
                            put("vocalRegisterOrSpecialty", cred.vocalRegisterOrSpecialty)
                            put("contributionScope", cred.contributionScope)
                            put("royaltySplitPercent", cred.royaltySplitPercent)
                            put("creditStatus", cred.creditStatus)
                        }
                    )
                }
            })
            put("revisionsCount", revisions.size)
            put("royaltiesRecordedCount", royalties.size)
        }.toString(2)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val ORIGINAL_SOURCE_ASSET_ID = "music-anika-original-source"
        const val INTEGRATED_ASSET_ID = "music-anika-southern-west-coast-heavy"

        val ORIGINAL_LYRICS_SPEC_SUMMARY = """
            ORIGINAL ANIKA INC TRACK — SOURCE VERSION (PRESERVED)
            Performers: Anika (Lead Rapper) & Sara (Melodic Hooks)
            Structure: Original Intro + 12 Original Anika Verses + Sara Hooks
            
            Preserved Lyrical & Sound Pillars:
            • Lamborghini and Cadillac imagery
            • Independent music creation & studio production
            • Financial ambition & building the platform
            • Engineering and developing independently
            • 432 Hz and 528 Hz frequency & sound design
            
            Note: Source original arrangement is locked as a non-overwritten baseline record.
        """.trimIndent()

        val INTEGRATED_ARRANGEMENT_LYRICS = """
            INTRO — Leonard
            (Deep baritone, short spoken delivery)
            "Kick in. No talk."

            VERSE 1 — Leonard
            Cold night air and the Lambo idling low
            Smoke curling thick where the heavy blunts go
            Hood rats barking while we counting up the bank
            Sub-kick banging like a round in the tank
            Never chased a name, never begged for a dime
            Built it from the dirt on a cold-blooded grind
            Engine got a growl when we drop it in gear
            Real ones salute when the low-end near

            HOOK — Sara
            Sub-bass rolling through the dark of the night
            Lambo smoke rising in the streetlamp light
            Hood rats talking while we ride right past
            Anika Inc built to make it all last
            (Ooh, let the heavy kick ride)
            (Yeah, West Coast heavy on the slide)

            VERSE 2 — Leonard
            Low-end knocking through the floor of the ride
            Lambo sliding sideways on the West Coast glide
            Hood rats mad 'cause they never get a seat
            Smoke hanging heavy on a dead-end street
            Eight-oh-eight punching with a slow, mean roll
            Got a cold-steel grip on the whole damn soul
            No soft excuses when the pressure get tight
            We the ones dictating how the block move tonight

            VERSE 3 — Nevaeh
            Step in with the snap, yeah, my cadence stay clean
            High-register bite cutting straight through the scene
            Hood rats watching with a bitter little stare
            Smoke rising heavy in the midnight air
            Sub-kick hitting with a crisp, hard crack
            Never step forward just to take a step back
            Sharp tongue rolling on a cold West track
            Once we lock in, ain't no turning it back

            VERSE 4 — Leonard
            V12 rumbling with a low, dark hum
            Hood rats wondering where the real work come from
            Light another blunt let the sub-kick pound
            Heavy 808 shaking up the concrete ground
            Never played a role just to fit in the crowd
            Keep the actions sharp while the rumors stay loud
            Anika Incorporated on a cold-steel run
            Put the whole block on notice till the night is done

            [REPEAT SARA HOOK]

            VERSE 5 — Leonard
            Last bar dropping with the sub-kick wide
            Lambo rolling out on a cold West glide
            Hood rats mad while we stack it high
            Smoke in the air till the night run dry
            Kick drum slamming with a final blow
            That's how Anika Inc run the whole damn show

            TECHNOLOGY BRIDGE — INTEGRATED EDITION
            [Sara — High Soprano]
            432 steady, 528 bright
            Technology rising through the night
            Lambo and Cadillac rolling in sight
            Anika Inc building the future right

            [Leonard — Deep Baritone]
            No middleman, we build our own
            Code in the system, infrastructure grown
            From the studio straight to the cloud
            Anika Inc, let the bass speak loud

            FINAL COMBINED HOOK — Sara + Gang Vocals
            Sub-bass rolling through the dark of the night
            Technology shining in the streetlamp light
            Leonard, Anika, Sara on the track
            Nevaeh brings the fire, ain't no holding back
            Anika Inc built to make it all last!

            OUTRO — Leonard
            (Deep Baritone)
            Music.
            Technology.
            Engineering.
            One vision. One production.
            Anika Incorporated.
            Out.
        """.trimIndent()
    }
}
