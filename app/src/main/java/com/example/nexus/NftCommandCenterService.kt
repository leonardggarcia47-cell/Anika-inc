package com.example.nexus

import com.example.data.local.NftAgentDao
import com.example.data.model.MusicAssetEntity
import com.example.data.model.MusicRoyaltyRecordEntity
import com.example.data.model.NftAgentRepoWorkflowEntity
import com.example.data.model.NftAuditOperationEntity
import com.example.data.model.NftBuilderConnectorEntity
import com.example.data.model.NftDraftAssetEntity
import com.example.data.model.NftMarketplaceListingEntity
import com.example.data.model.NftServiceAccountDelegationEntity
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.TokenCollateralCheckResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

interface AgentCodeWorkflowGenerator {
    suspend fun generateWorkflowArtifact(
        assignedAgent: String,
        targetRepo: String,
        workflowType: String,
        objective: String,
    ): Result<Pair<String, String>>
}

class FirebaseAgentCodeWorkflowGenerator : AgentCodeWorkflowGenerator {
    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
        )
    }

    override suspend fun generateWorkflowArtifact(
        assignedAgent: String,
        targetRepo: String,
        workflowType: String,
        objective: String,
    ): Result<Pair<String, String>> {
        val prompt = """
            You are $assignedAgent operating for ANIKA INC inside repository $targetRepo.
            Workflow Type: $workflowType
            Objective: $objective
            Produce clean, production-ready code or GitHub Actions YAML tailored to ANIKA Base Mainnet (8453) & ERC-721/1155 NFT infrastructure. Keep output under 45 lines.
        """.trimIndent()
        return try {
            val text = withTimeout(25_000L) {
                val sb = StringBuilder()
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString().trim().also { require(it.isNotBlank()) }
            }
            Result.success(text to "gemini-4-hydrogen")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            try {
                val text = withTimeout(35_000L) {
                    val sb = StringBuilder()
                    fallbackModel.generateContentStream(prompt).collect { chunk ->
                        chunk.text?.let { sb.append(it) }
                    }
                    sb.toString().trim().also { require(it.isNotBlank()) }
                }
                Result.success(text to "gemini-3.5-flash-lite")
            } catch (fallbackErr: CancellationException) {
                throw fallbackErr
            } catch (fallbackErr: Exception) {
                Result.failure(
                    IllegalStateException(
                        fallbackErr.localizedMessage ?: "Agent code generation failed",
                        fallbackErr,
                    ),
                )
            }
        }
    }
}

data class WalletInventorySnapshot(
    val telemetry: BaseAddressRpcTelemetry,
    val holdingCheck: TokenCollateralCheckResult?,
)

class NftCommandCenterService(
    private val dao: NftAgentDao,
    private val baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
    private val codeGenerator: AgentCodeWorkflowGenerator = FirebaseAgentCodeWorkflowGenerator(),
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    val serviceDelegationsFlow: Flow<List<NftServiceAccountDelegationEntity>> = dao.observeServiceDelegations()
    val marketplaceListingsFlow: Flow<List<NftMarketplaceListingEntity>> = dao.observeMarketplaceListings()
    val agentRepoWorkflowsFlow: Flow<List<NftAgentRepoWorkflowEntity>> = dao.observeAgentRepoWorkflows()

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (dao.getServiceDelegationsOnce().isEmpty()) {
            listOf(
                NftServiceAccountDelegationEntity(
                    id = "svc-ai-studio",
                    agentName = "ANIKA AI Studio & Music NFT Agent",
                    serviceAccountId = "sa-anika-nft-studio@anika.internal",
                    scopeCsv = "CREATE_DRAFT,GEN_ART,GEN_METADATA,CONVERT_MUSIC_NFT",
                    requiresOperatorAuthorization = false,
                    isDelegationActive = true,
                    delegatedBy = "Leonard Garcia (Owner)",
                    lastExecutedSummary = "Active — authorized for ERC-721/1155 drafting, Gemini artwork, and Music-to-NFT packaging.",
                    updatedAtEpochMs = now,
                ),
                NftServiceAccountDelegationEntity(
                    id = "svc-github-automation",
                    agentName = "ANIKA AI GitHub Engineering Agent",
                    serviceAccountId = "sa-anika-github-app@anika.internal",
                    scopeCsv = "CREATE_REPO_PLAN,WRITE_INTEGRATION_CODE,BRANCH_COMMIT_PR,CI_WORKFLOW",
                    requiresOperatorAuthorization = false,
                    isDelegationActive = true,
                    delegatedBy = "Leonard Garcia (Owner)",
                    lastExecutedSummary = "Active — operates within allowlisted repositories via short-lived GitHub App tokens.",
                    updatedAtEpochMs = now,
                ),
                NftServiceAccountDelegationEntity(
                    id = "svc-marketplace-listing",
                    agentName = "ANIKA Marketplace Listing Agent",
                    serviceAccountId = "sa-anika-marketplaces@anika.internal",
                    scopeCsv = "DISCOVER_COLLECTION,STAGE_LISTING,SYNC_OPENSEA_MAGICEDEN_RARIBLE",
                    requiresOperatorAuthorization = false,
                    isDelegationActive = true,
                    delegatedBy = "Leonard Garcia (Owner)",
                    lastExecutedSummary = "Active — prepares Seaport / Magic Eden / Rarible listings without autonomous fund transfers.",
                    updatedAtEpochMs = now,
                ),
                NftServiceAccountDelegationEntity(
                    id = "svc-wallet-custody",
                    agentName = "Coinbase Self-Custody Protected Gate",
                    serviceAccountId = "org.toshi (User Hardware/App Approval)",
                    scopeCsv = "SIGN_MINT_TX,SIGN_TRANSFER_TX,DEPLOY_CONTRACT",
                    requiresOperatorAuthorization = true,
                    isDelegationActive = true,
                    delegatedBy = "Protected Operator Policy",
                    lastExecutedSummary = "Mandatory user approval in Coinbase Wallet — service accounts can never auto-sign wallet transactions.",
                    updatedAtEpochMs = now,
                ),
            ).forEach { dao.upsertServiceDelegation(it) }
        }

        val existingConnectors = dao.getBuilderConnectorsOnce()
        val utcNow = Instant.now().toString()
        val additionalConnectors = listOf(
            NftBuilderConnectorEntity(
                id = "conn-pinata-ipfs",
                connectorName = "Pinata IPFS Pinning Gateway",
                category = "STORAGE_IPFS",
                endpointOrPackage = "https://api.pinata.cloud/pinning",
                authModel = "Pinned CID / JWT Service Token",
                status = "REQUIRES_API_KEY",
                isEnabled = true,
                lastPingUtc = utcNow,
            ),
            NftBuilderConnectorEntity(
                id = "conn-video-pipeline",
                connectorName = "ANIKA Video NFT Frame & Manifest Pipeline",
                category = "VIDEO_PIPELINE",
                endpointOrPackage = "Firebase.ai (Nano Banana 2.1 + 4 Hydrogen)",
                authModel = "Firebase App Check Attested",
                status = "READY",
                isEnabled = true,
                lastPingUtc = utcNow,
            ),
            NftBuilderConnectorEntity(
                id = "conn-github-ci-deployer",
                connectorName = "GitHub Actions CI/CD Runner",
                category = "VCS_AGENT",
                endpointOrPackage = "https://api.github.com/actions",
                authModel = "GitHub App Installation Workflow Trigger",
                status = "REQUIRES_API_KEY",
                isEnabled = true,
                lastPingUtc = utcNow,
            ),
        )
        additionalConnectors.forEach { add ->
            if (existingConnectors.none { it.id == add.id }) {
                dao.upsertBuilderConnector(add)
            }
        }

        if (dao.getMarketplaceListingsOnce().isEmpty()) {
            dao.upsertMarketplaceListing(
                NftMarketplaceListingEntity(
                    id = "lst-anika-opensea-starter",
                    draftId = NftAgentSuiteEngine.DEFAULT_DRAFT_ID,
                    assetName = "Anika Sovereign Emblem #001",
                    marketplaceKey = "OPENSEA",
                    tokenStandard = "ERC-721",
                    listPriceEth = "0.05",
                    currencySymbol = "ETH",
                    royaltyBps = 500,
                    listingStatus = "STAGED_DRAFT",
                    externalOrderOrUrl = "Staged locally — requires onchain mint + OpenSea API key",
                    createdAtEpochMs = now,
                ),
            )
        }

        if (dao.getAgentRepoWorkflowsOnce().isEmpty()) {
            dao.upsertAgentRepoWorkflow(
                NftAgentRepoWorkflowEntity(
                    id = "wf-base-erc721-ci",
                    assignedAgent = "Meta Muse GitHub Agent",
                    targetRepoFullName = "leonardggarcia47-cell/Anika-inc",
                    workflowType = "CI_TEST_DEPLOY_WORKFLOW",
                    generatedFilePath = ".github/workflows/anika-nft-base-ci.yml",
                    generatedCodeOrPlan = DEFAULT_CI_WORKFLOW_YAML,
                    modelUsed = "template-verified",
                    executionStatus = "CODE_GENERATED_STAGED",
                    createdAtEpochMs = now,
                ),
            )
        }
    }

    suspend fun toggleServiceDelegation(delegationId: String): Result<NftServiceAccountDelegationEntity> {
        val current = dao.getServiceDelegationsOnce().firstOrNull { it.id == delegationId }
            ?: return Result.failure(IllegalArgumentException("Delegation '$delegationId' not found."))
        if (current.requiresOperatorAuthorization) {
            return Result.failure(
                SecurityException("Protected Wallet Custody policy cannot disable explicit user authorization."),
            )
        }
        val updated = current.copy(
            isDelegationActive = !current.isDelegationActive,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertServiceDelegation(updated)
        return Result.success(updated)
    }

    private suspend fun verifyServiceDelegationActive(delegationId: String): Boolean {
        val delegation = dao.getServiceDelegationsOnce().firstOrNull { it.id == delegationId }
        return delegation == null || delegation.isDelegationActive
    }

    suspend fun createTypedDraftAsset(
        collectionId: String,
        name: String,
        mediaType: String,
        tokenStandard: String,
        tokenIdOrSupply: String,
        artPrompt: String,
        creatorAttribution: String,
        ownerAttribution: String,
    ): Result<NftDraftAssetEntity> {
        if (!verifyServiceDelegationActive("svc-ai-studio")) {
            return Result.failure(SecurityException("Service account 'svc-ai-studio' is paused by operator."))
        }
        val now = System.currentTimeMillis()
        val id = "draft-${UUID.randomUUID().toString().take(8)}"
        val collection = dao.getCollectionsOnce().firstOrNull { it.id == collectionId }
        val normalizedMedia = when (mediaType.uppercase(Locale.US)) {
            "MUSIC_NFT" -> "MUSIC_NFT"
            "VIDEO_NFT" -> "VIDEO_NFT"
            "COLLECTION_PASS" -> "COLLECTION_PASS"
            else -> "ARTWORK"
        }
        val normalizedStandard = if (tokenStandard.uppercase(Locale.US).contains("1155")) "ERC-1155" else "ERC-721"
        val cleanSupply = tokenIdOrSupply.trim().ifBlank { if (normalizedStandard == "ERC-1155") "100" else "1" }
        val cleanName = name.trim().ifBlank { "ANIKA ${normalizedMedia.replace('_', ' ')}" }
        val cleanPrompt = artPrompt.trim().ifBlank {
            when (normalizedMedia) {
                "VIDEO_NFT" -> "Cinematic anamorphic dark emerald & obsidian architectural motion keyframe for $cleanName"
                "MUSIC_NFT" -> "1990s Southern West Coast heavy luxury soundscape album cover for $cleanName"
                else -> "Futuristic dark obsidian and electric cyan autonomous emblem for $cleanName"
            }
        }
        val creator = creatorAttribution.trim().ifBlank { "ANIKA INCORPORATED / Meta Muse" }
        val owner = ownerAttribution.trim().ifBlank { "Leonard Garcia (${LeonardGarciaRegistry.VALIDATOR_ENS})" }
        val attrs = JSONArray().apply {
            put(JSONObject().put("trait_type", "Media Category").put("value", normalizedMedia))
            put(JSONObject().put("trait_type", "Token Standard").put("value", normalizedStandard))
            put(JSONObject().put("trait_type", "Edition Supply").put("value", cleanSupply))
            put(JSONObject().put("trait_type", "Network").put("value", collection?.chainName ?: "Base"))
        }
        val digest = NftAgentSuiteEngine.sha256Hex("$id|$cleanName|$normalizedMedia|$normalizedStandard|$cleanSupply")
        val metadata = JSONObject().apply {
            put("name", cleanName)
            put("description", "$normalizedMedia asset in ${collection?.name ?: "ANIKA Vault"} ($normalizedStandard).")
            put("image", "")
            put("external_url", "https://basescan.org/address/${LeonardGarciaRegistry.VALIDATOR_ADDRESS}")
            put("attributes", attrs)
            put(
                "provenance",
                JSONObject()
                    .put("media_type", normalizedMedia)
                    .put("standard", normalizedStandard)
                    .put("supply", cleanSupply)
                    .put("creator_attribution", creator)
                    .put("owner_attribution", owner)
                    .put("sha256", digest),
            )
        }
        val draft = NftDraftAssetEntity(
            id = id,
            collectionId = collectionId,
            name = cleanName,
            description = "$normalizedMedia draft ($normalizedStandard) for ${collection?.name ?: "ANIKA Vault"}.",
            artPrompt = cleanPrompt,
            imageLocalPath = "",
            imageModelUsed = "Not Generated Yet",
            attributesJson = attrs.toString(),
            tokenMetadataJson = metadata.toString(2),
            provenanceSha256 = digest,
            creatorAttribution = creator,
            ownerAttribution = owner,
            mintStatus = "DRAFT",
            preparedTxTo = null,
            preparedTxDataHex = null,
            preparedTxValueWeiHex = null,
            preparedChainId = collection?.chainId ?: LeonardGarciaRegistry.BASE_CHAIN_ID,
            signedTxHash = null,
            marketplacePublishStatus = "NOT_PUBLISHED",
            assetMediaType = normalizedMedia,
            tokenStandard = normalizedStandard,
            tokenIdOrSupply = cleanSupply,
            sourceMusicAssetId = null,
            onchainVerificationStatus = "UNVERIFIED",
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )
        dao.upsertDraftAsset(draft)
        dao.insertAuditOperation(
            NftAuditOperationEntity(
                id = "audit-${UUID.randomUUID().toString().take(8)}",
                draftId = draft.id,
                operationType = "AGENT_WORKFLOW_RUN",
                actorAgent = "ANIKA AI Studio Service Account",
                networkOrPlatform = "${collection?.chainName ?: "Base"} ($normalizedStandard)",
                status = "COMPLETED",
                txOrPrReference = draft.id,
                detailSummary = "Created $normalizedMedia ($normalizedStandard, supply=$cleanSupply) draft via delegated service account.",
                timestampEpochMs = now,
            ),
        )
        return Result.success(draft)
    }

    suspend fun convertMusicAssetToNftDraft(
        musicAsset: MusicAssetEntity,
        collectionId: String,
        tokenStandard: String,
        supplyCount: String,
        royalties: List<MusicRoyaltyRecordEntity>,
    ): Result<NftDraftAssetEntity> {
        if (!verifyServiceDelegationActive("svc-ai-studio")) {
            return Result.failure(SecurityException("Service account 'svc-ai-studio' is paused by operator."))
        }
        val now = System.currentTimeMillis()
        val id = "draft-music-${UUID.randomUUID().toString().take(8)}"
        val normalizedStandard = if (tokenStandard.uppercase(Locale.US).contains("1155")) "ERC-1155" else "ERC-721"
        val cleanSupply = supplyCount.trim().ifBlank { if (normalizedStandard == "ERC-1155") "100" else "1" }
        val totalLoggedRoyaltiesUsd = royalties.filter { it.assetId == musicAsset.id }.sumOf { it.amountUsd }

        val attrs = JSONArray().apply {
            put(JSONObject().put("trait_type", "Media Type").put("value", "MUSIC_NFT"))
            put(JSONObject().put("trait_type", "Performers").put("value", musicAsset.artistCredits))
            put(JSONObject().put("trait_type", "Genre").put("value", musicAsset.genre))
            put(JSONObject().put("trait_type", "BPM / Key").put("value", "${musicAsset.bpm} BPM • ${musicAsset.musicalKey}"))
            put(JSONObject().put("trait_type", "Frequencies").put("value", musicAsset.frequencyReferences))
            put(JSONObject().put("trait_type", "Audio Master Format").put("value", musicAsset.audioFormat))
            put(JSONObject().put("trait_type", "ISRC").put("value", musicAsset.isrcCode))
        }
        val digest = NftAgentSuiteEngine.sha256Hex(
            "${musicAsset.id}|${musicAsset.digitalProvenanceSha256}|${musicAsset.audioMasterUri}|$normalizedStandard|$cleanSupply",
        )
        val metadata = JSONObject().apply {
            put("name", "${musicAsset.trackTitle} — Master Music NFT")
            put("description", "Official Music NFT package converted from ANIKA Music Asset Registry (${musicAsset.artistCredits}). ${musicAsset.integrationSummary}")
            put("animation_url", musicAsset.audioMasterUri)
            put("image", musicAsset.coverArtUrl)
            put("external_url", musicAsset.musicVideoUrl)
            put("attributes", attrs)
            put(
                "music_rights_and_provenance",
                JSONObject()
                    .put("source_music_asset_id", musicAsset.id)
                    .put("composition_ownership", musicAsset.compositionOwnership)
                    .put("master_ownership", musicAsset.masterRecordingOwnership)
                    .put("isrc", musicAsset.isrcCode)
                    .put("upc", musicAsset.upcCode)
                    .put("music_sha256", musicAsset.digitalProvenanceSha256)
                    .put("logged_royalties_usd", totalLoggedRoyaltiesUsd),
            )
        }
        val draft = NftDraftAssetEntity(
            id = id,
            collectionId = collectionId,
            name = "${musicAsset.trackTitle} — Music NFT",
            description = "Converted from Music Asset Registry (${musicAsset.artistCredits}, ${musicAsset.audioFormat}).",
            artPrompt = "Luxury 1990s Southern & West Coast heavy studio cover art for '${musicAsset.trackTitle}' featuring obsidian chrome typography, golden 432Hz/528Hz harmonic rings, and ANIKA INC emblem",
            imageLocalPath = "",
            imageModelUsed = "Not Generated Yet",
            attributesJson = attrs.toString(),
            tokenMetadataJson = metadata.toString(2),
            provenanceSha256 = digest,
            creatorAttribution = "${musicAsset.organization} / ${musicAsset.artistCredits}",
            ownerAttribution = "${musicAsset.catalogOwner} (${LeonardGarciaRegistry.VALIDATOR_ENS})",
            mintStatus = "METADATA_GENERATED",
            preparedTxTo = null,
            preparedTxDataHex = null,
            preparedTxValueWeiHex = null,
            preparedChainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
            signedTxHash = null,
            marketplacePublishStatus = "NOT_PUBLISHED",
            assetMediaType = "MUSIC_NFT",
            tokenStandard = normalizedStandard,
            tokenIdOrSupply = cleanSupply,
            sourceMusicAssetId = musicAsset.id,
            onchainVerificationStatus = "UNVERIFIED",
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )
        dao.upsertDraftAsset(draft)
        dao.insertAuditOperation(
            NftAuditOperationEntity(
                id = "audit-${UUID.randomUUID().toString().take(8)}",
                draftId = draft.id,
                operationType = "MUSIC_TO_NFT",
                actorAgent = "Music NFT Division (svc-ai-studio)",
                networkOrPlatform = "Base (8453) • $normalizedStandard",
                status = "COMPLETED",
                txOrPrReference = musicAsset.id,
                detailSummary = "Converted '${musicAsset.trackTitle}' (${musicAsset.audioFormat}) into $normalizedStandard Music NFT draft.",
                timestampEpochMs = now,
            ),
        )
        return Result.success(draft)
    }

    suspend fun stageMultiMarketplaceListings(
        draftId: String,
        marketplaceKeys: List<String>,
        listPriceEth: String,
        royaltyBps: Int,
    ): Result<List<NftMarketplaceListingEntity>> {
        if (!verifyServiceDelegationActive("svc-marketplace-listing")) {
            return Result.failure(SecurityException("Service account 'svc-marketplace-listing' is paused by operator."))
        }
        val draft = dao.getDraftAssetsOnce().firstOrNull { it.id == draftId }
            ?: return Result.failure(IllegalArgumentException("Draft '$draftId' not found."))
        val now = System.currentTimeMillis()
        val created = marketplaceKeys.distinct().map { key ->
            val cleanKey = key.trim().uppercase(Locale.US)
            val status = when {
                cleanKey == "RARIBLE" -> "CREDENTIALS_REQUIRED"
                draft.signedTxHash.isNullOrBlank() -> "STAGED_DRAFT"
                else -> "CREDENTIALS_REQUIRED"
            }
            val note = when (cleanKey) {
                "RARIBLE" -> "Rarible adapter interface staged (docs.rarible.org) — live API signing pending"
                "OPENSEA" -> "Seaport order manifest staged for ${draft.tokenStandard} @ $listPriceEth ETH (requires mint + OpenSea key)"
                else -> "Magic Eden multi-chain listing staged @ $listPriceEth ETH"
            }
            val item = NftMarketplaceListingEntity(
                id = "lst-${cleanKey.lowercase(Locale.US)}-${UUID.randomUUID().toString().take(6)}",
                draftId = draft.id,
                assetName = draft.name,
                marketplaceKey = cleanKey,
                tokenStandard = draft.tokenStandard,
                listPriceEth = listPriceEth.trim().ifBlank { "0.05" },
                currencySymbol = "ETH",
                royaltyBps = royaltyBps.coerceIn(0, 2500),
                listingStatus = status,
                externalOrderOrUrl = note,
                createdAtEpochMs = now,
            )
            dao.upsertMarketplaceListing(item)
            item
        }
        dao.upsertDraftAsset(
            draft.copy(
                marketplacePublishStatus = "LISTING_STAGED",
                updatedAtEpochMs = now,
            ),
        )
        dao.insertAuditOperation(
            NftAuditOperationEntity(
                id = "audit-${UUID.randomUUID().toString().take(8)}",
                draftId = draft.id,
                operationType = "MARKETPLACE_LISTING",
                actorAgent = "ANIKA Listing Agent (svc-marketplace-listing)",
                networkOrPlatform = marketplaceKeys.joinToString(),
                status = "COMPLETED",
                txOrPrReference = "${created.size} staged listings",
                detailSummary = "Staged multi-marketplace listings across ${marketplaceKeys.joinToString()} @ $listPriceEth ETH (${draft.tokenStandard}). No fake onchain listing submitted.",
                timestampEpochMs = now,
            ),
        )
        return Result.success(created)
    }

    suspend fun runAgentGitHubWorkflow(
        assignedAgent: String,
        owner: String,
        repo: String,
        workflowType: String,
        objective: String,
        installationTokenOptional: String? = null,
    ): Result<NftAgentRepoWorkflowEntity> {
        if (!verifyServiceDelegationActive("svc-github-automation")) {
            return Result.failure(SecurityException("Service account 'svc-github-automation' is paused by operator."))
        }
        val cleanOwner = owner.trim().ifBlank { "leonardggarcia47-cell" }
        val cleanRepo = repo.trim().ifBlank { "Anika-inc" }
        val fullRepo = "$cleanOwner/$cleanRepo"
        val now = System.currentTimeMillis()
        val policy = dao.getGitHubRepoPoliciesOnce().firstOrNull {
            it.owner.equals(cleanOwner, ignoreCase = true) && it.repo.equals(cleanRepo, ignoreCase = true)
        }
        if (workflowType != "REPO_BOOTSTRAP" && (policy == null || !policy.isAllowlisted)) {
            val deniedMsg = "Repository '$fullRepo' is not allowlisted for delegated agent commits."
            val wf = NftAgentRepoWorkflowEntity(
                id = "wf-${UUID.randomUUID().toString().take(8)}",
                assignedAgent = assignedAgent,
                targetRepoFullName = fullRepo,
                workflowType = workflowType,
                generatedFilePath = "BLOCKED",
                generatedCodeOrPlan = deniedMsg,
                modelUsed = "policy-gate",
                executionStatus = "DENIED_BY_ALLOWLIST",
                createdAtEpochMs = now,
            )
            dao.upsertAgentRepoWorkflow(wf)
            dao.insertAuditOperation(
                NftAuditOperationEntity(
                    id = "audit-${UUID.randomUUID().toString().take(8)}",
                    draftId = null,
                    operationType = "AGENT_WORKFLOW_RUN",
                    actorAgent = assignedAgent,
                    networkOrPlatform = "GitHub ($fullRepo)",
                    status = "DENIED_BY_ALLOWLIST",
                    txOrPrReference = workflowType,
                    detailSummary = deniedMsg,
                    timestampEpochMs = now,
                ),
            )
            return Result.failure(SecurityException(deniedMsg))
        }

        val generatedResult = codeGenerator.generateWorkflowArtifact(
            assignedAgent = assignedAgent,
            targetRepo = fullRepo,
            workflowType = workflowType,
            objective = objective,
        )
        val (generatedCode, modelUsed) = generatedResult.getOrElse {
            val fallbackScaffold = when (workflowType) {
                "CI_TEST_DEPLOY_WORKFLOW" -> DEFAULT_CI_WORKFLOW_YAML
                "REPO_BOOTSTRAP" -> "# Repository Bootstrap Spec for $fullRepo\n# Objective: $objective\n# Auth: GitHub App Installation Service Account"
                else -> "// ANIKA Integration Module for $fullRepo\n// Objective: $objective\n// Prepared by $assignedAgent"
            }
            fallbackScaffold to "deterministic-template"
        }

        val filePath = when (workflowType) {
            "CI_TEST_DEPLOY_WORKFLOW" -> ".github/workflows/anika-nft-agent-ci.yml"
            "REPO_BOOTSTRAP" -> "README.md"
            else -> "contracts/AnikaBaseNftAgentBridge.sol"
        }

        val cleanToken = installationTokenOptional?.trim().orEmpty()
        var finalStatus = "CODE_GENERATED_STAGED"
        if (cleanToken.isNotBlank() && workflowType == "REPO_BOOTSTRAP") {
            val repoCreated = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = JSONObject()
                        .put("name", cleanRepo)
                        .put("description", objective.ifBlank { "ANIKA INC NFT & Digital Asset Repository" })
                        .put("private", true)
                        .toString()
                    val req = Request.Builder()
                        .url("https://api.github.com/user/repos")
                        .header("Accept", "application/vnd.github+json")
                        .header("Authorization", "Bearer $cleanToken")
                        .header("X-GitHub-Api-Version", "2022-11-28")
                        .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                        .build()
                    httpClient.newCall(req).execute().use { it.code in 200..299 }
                }.getOrDefault(false)
            }
            if (repoCreated) {
                finalStatus = "REPO_CREATED"
            } else {
                finalStatus = "BLOCKED_MISSING_CREDENTIALS"
            }
        } else if (cleanToken.isNotBlank()) {
            finalStatus = "BLOCKED_MISSING_CREDENTIALS"
        }

        val wf = NftAgentRepoWorkflowEntity(
            id = "wf-${UUID.randomUUID().toString().take(8)}",
            assignedAgent = assignedAgent,
            targetRepoFullName = fullRepo,
            workflowType = workflowType,
            generatedFilePath = filePath,
            generatedCodeOrPlan = generatedCode,
            modelUsed = modelUsed,
            executionStatus = finalStatus,
            createdAtEpochMs = now,
        )
        dao.upsertAgentRepoWorkflow(wf)
        dao.insertAuditOperation(
            NftAuditOperationEntity(
                id = "audit-${UUID.randomUUID().toString().take(8)}",
                draftId = null,
                operationType = "AGENT_WORKFLOW_RUN",
                actorAgent = "$assignedAgent (svc-github-automation)",
                networkOrPlatform = "GitHub ($fullRepo)",
                status = "COMPLETED",
                txOrPrReference = filePath,
                detailSummary = "Generated $workflowType artifact ($modelUsed) -> $finalStatus.",
                timestampEpochMs = now,
            ),
        )
        return Result.success(wf)
    }

    suspend fun prepareNftTransferTransaction(
        draftId: String,
        contractAddress: String,
        fromAddress: String,
        toAddress: String,
        tokenId: Long,
        standard: String,
        amount: Long = 1L,
        chainId: Long = LeonardGarciaRegistry.BASE_CHAIN_ID,
    ): Result<NftDraftAssetEntity> {
        val cleanContract = contractAddress.trim()
        val cleanFrom = fromAddress.trim()
        val cleanTo = toAddress.trim()
        if (!EVM_ADDRESS_REGEX.matches(cleanContract) || !EVM_ADDRESS_REGEX.matches(cleanFrom) || !EVM_ADDRESS_REGEX.matches(cleanTo)) {
            return Result.failure(IllegalArgumentException("Enter valid 0x contract, sender, and recipient EVM addresses."))
        }
        val draft = dao.getDraftAssetsOnce().firstOrNull { it.id == draftId }
            ?: return Result.failure(IllegalArgumentException("Draft '$draftId' not found."))

        val calldata = if (standard.uppercase(Locale.US).contains("1155")) {
            NftAgentSuiteEngine.encodeErc1155TransferCalldata(cleanFrom, cleanTo, tokenId, amount)
        } else {
            NftAgentSuiteEngine.encodeErc721TransferCalldata(cleanFrom, cleanTo, tokenId)
        }
        val now = System.currentTimeMillis()
        val updated = draft.copy(
            mintStatus = "TRANSFER_TX_PREPARED",
            preparedTxTo = cleanContract,
            preparedTxDataHex = calldata,
            preparedTxValueWeiHex = "0x0",
            preparedChainId = chainId,
            updatedAtEpochMs = now,
        )
        dao.upsertDraftAsset(updated)
        dao.insertAuditOperation(
            NftAuditOperationEntity(
                id = "audit-${UUID.randomUUID().toString().take(8)}",
                draftId = draftId,
                operationType = "WALLET_TX_PREPARED",
                actorAgent = "ANIKA Custody Gate",
                networkOrPlatform = "Base (Chain ID $chainId)",
                status = "AUTHORIZATION_REQUIRED",
                txOrPrReference = cleanContract,
                detailSummary = "Prepared unsigned ${if (standard.contains("1155")) "ERC-1155" else "ERC-721"} safeTransferFrom(tokenId=$tokenId) to $cleanTo. Requires explicit Coinbase Wallet user authorization.",
                timestampEpochMs = now,
            ),
        )
        return Result.success(updated)
    }

    suspend fun verifyTransactionOnBase(
        txHash: String,
        draftIdOptional: String? = null,
        customRpcUrl: String? = null,
    ): Result<BaseTxVerificationResult> {
        val res = baseRpcClient.verifyTransaction(txHash, customRpcUrl)
        val now = System.currentTimeMillis()
        res.fold(
            onSuccess = { tx ->
                if (!draftIdOptional.isNullOrBlank()) {
                    dao.getDraftAssetsOnce().firstOrNull { it.id == draftIdOptional }?.let { draft ->
                        dao.upsertDraftAsset(
                            draft.copy(
                                onchainVerificationStatus = tx.statusLabel,
                                signedTxHash = if (tx.isIndexed) tx.txHash else draft.signedTxHash,
                                updatedAtEpochMs = now,
                            ),
                        )
                    }
                }
                dao.insertAuditOperation(
                    NftAuditOperationEntity(
                        id = "audit-${UUID.randomUUID().toString().take(8)}",
                        draftId = draftIdOptional,
                        operationType = "TX_VERIFIED",
                        actorAgent = "Base Mainnet RPC Verifier",
                        networkOrPlatform = tx.rpcEndpoint,
                        status = "COMPLETED",
                        txOrPrReference = tx.txHash,
                        detailSummary = "Onchain verification result: ${tx.statusLabel} (Block=${tx.blockNumber ?: "pending"}).",
                        timestampEpochMs = now,
                    ),
                )
            },
            onFailure = { err ->
                dao.insertAuditOperation(
                    NftAuditOperationEntity(
                        id = "audit-${UUID.randomUUID().toString().take(8)}",
                        draftId = draftIdOptional,
                        operationType = "TX_VERIFIED",
                        actorAgent = "Base Mainnet RPC Verifier",
                        networkOrPlatform = "Base (Chain ID 8453)",
                        status = "FAILED",
                        txOrPrReference = txHash,
                        detailSummary = err.localizedMessage ?: "RPC verification failed.",
                        timestampEpochMs = now,
                    ),
                )
            },
        )
        return res
    }

    suspend fun fetchWalletInventory(
        ownerAddress: String,
        contractAddressOptional: String? = null,
        tokenId: String = "1",
        standard: String = "ERC721",
        customRpcUrl: String? = null,
    ): Result<WalletInventorySnapshot> {
        val cleanOwner = ownerAddress.trim()
        val telemetryResult = baseRpcClient.fetchAddressTelemetry(cleanOwner, customRpcUrl)
        if (telemetryResult.isFailure) {
            return Result.failure(telemetryResult.exceptionOrNull()!!)
        }
        val cleanContract = contractAddressOptional?.trim().orEmpty()
        val holdingCheck = if (EVM_ADDRESS_REGEX.matches(cleanContract)) {
            baseRpcClient.verifyTokenCollateral(
                contractAddress = cleanContract,
                ownerAddress = cleanOwner,
                tokenId = tokenId,
                standard = standard,
                customRpcUrl = customRpcUrl,
            ).getOrNull()
        } else {
            null
        }
        return Result.success(WalletInventorySnapshot(telemetry = telemetryResult.getOrThrow(), holdingCheck = holdingCheck))
    }

    companion object {
        private val EVM_ADDRESS_REGEX = Regex("^0x[0-9a-fA-F]{40}$")
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val DEFAULT_CI_WORKFLOW_YAML = """
            name: ANIKA Base NFT CI & Metadata Validation
            on:
              pull_request:
                paths: ['metadata/nfts/**', 'contracts/**']
            jobs:
              validate:
                runs-on: ubuntu-latest
                steps:
                  - uses: actions/checkout@v4
                  - name: Validate ERC-721 / ERC-1155 JSON Schemas
                    run: python3 -m json.tool metadata/nfts/*.json > /dev/null
        """.trimIndent()
    }
}
