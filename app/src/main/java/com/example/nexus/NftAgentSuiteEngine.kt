package com.example.nexus

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.NftAgentDao
import com.example.data.model.MusicAssetEntity
import com.example.data.model.MusicRoyaltyRecordEntity
import com.example.data.model.NftAgentRepoWorkflowEntity
import com.example.data.model.NftAuditOperationEntity
import com.example.data.model.NftBuilderConnectorEntity
import com.example.data.model.NftCollectionEntity
import com.example.data.model.NftDraftAssetEntity
import com.example.data.model.NftGitHubRepoPolicyEntity
import com.example.data.model.NftMarketplaceConnectorEntity
import com.example.data.model.NftMarketplaceListingEntity
import com.example.data.model.NftServiceAccountDelegationEntity
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.TokenCollateralCheckResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.math.BigInteger
import java.security.MessageDigest
import java.time.Instant
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class NftSuiteTab(val title: String) {
    STUDIO("AI Studio"),
    MUSIC_DIVISION("Music NFTs"),
    MARKETPLACES("Marketplaces"),
    GITHUB_AGENT("AI GitHub"),
    WALLET_MINT("Coinbase Wallet"),
    OPERATIONS("Connectors & Auth"),
}

sealed interface NftImageGenStatus {
    data object Idle : NftImageGenStatus
    data class Generating(val draftId: String, val modelId: String) : NftImageGenStatus
    data class Success(val draftId: String, val localPath: String, val modelId: String) : NftImageGenStatus
    data class Error(val draftId: String, val message: String) : NftImageGenStatus
}

data class NftAgentSuiteUiState(
    val activeTab: NftSuiteTab = NftSuiteTab.STUDIO,
    val collections: List<NftCollectionEntity> = emptyList(),
    val draftAssets: List<NftDraftAssetEntity> = emptyList(),
    val selectedCollectionId: String? = null,
    val selectedDraftId: String? = null,
    val gitHubRepoPolicies: List<NftGitHubRepoPolicyEntity> = emptyList(),
    val marketplaceConnectors: List<NftMarketplaceConnectorEntity> = emptyList(),
    val builderConnectors: List<NftBuilderConnectorEntity> = emptyList(),
    val auditOperations: List<NftAuditOperationEntity> = emptyList(),
    val serviceDelegations: List<NftServiceAccountDelegationEntity> = emptyList(),
    val marketplaceListings: List<NftMarketplaceListingEntity> = emptyList(),
    val agentRepoWorkflows: List<NftAgentRepoWorkflowEntity> = emptyList(),
    val musicRegistryAssets: List<MusicAssetEntity> = emptyList(),
    val musicRoyalties: List<MusicRoyaltyRecordEntity> = emptyList(),
    val walletTelemetry: BaseAddressRpcTelemetry? = null,
    val verifiedTxResult: BaseTxVerificationResult? = null,
    val verifiedTokenHolding: TokenCollateralCheckResult? = null,
    val imageGenStatus: NftImageGenStatus = NftImageGenStatus.Idle,
    val isGeneratingMetadata: Boolean = false,
    val isRunningMarketplaceDiscovery: Boolean = false,
    val isRunningGitHubJob: Boolean = false,
    val isVerifyingOnchain: Boolean = false,
    val lastPreparedPrPayload: String? = null,
    val lastBannerMessage: String? = null,
    val lastErrorMessage: String? = null,
)

data class GitHubPrJobOutcome(
    val status: String,
    val branchName: String,
    val filePath: String,
    val prUrlOrReference: String,
    val stagedPayloadPreview: String,
    val detailMessage: String,
)

interface RaribleMarketplaceAdapter {
    val providerName: String
    val docsUrl: String
    val implementationStatus: String
    suspend fun probeCollection(collectionAddressOrId: String): Result<String>
}

class DefaultRaribleStubAdapter : RaribleMarketplaceAdapter {
    override val providerName: String = "Rarible Protocol"
    override val docsUrl: String = "https://docs.rarible.org"
    override val implementationStatus: String = "ADAPTER_INTERFACE_ONLY"

    override suspend fun probeCollection(collectionAddressOrId: String): Result<String> {
        return Result.failure(
            UnsupportedOperationException(
                "Rarible connector is an adapter interface stub for future implementation ($docsUrl). Target: ${collectionAddressOrId.ifBlank { "unconfigured" }}",
            ),
        )
    }
}

interface NftStudioAiClient {
    suspend fun generateArtworkBitmap(prompt: String): Result<Pair<Bitmap, String>>
    suspend fun generateStructuredMetadataJson(
        name: String,
        collectionName: String,
        conceptPrompt: String,
        creatorAttribution: String,
        ownerAttribution: String,
    ): Result<Pair<JSONObject, String>>
}

class FirebaseNftStudioAiClient : NftStudioAiClient {

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_IMAGE_GEN,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            },
        )
    }

    private val metadataSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Official NFT item name"),
            "description" to Schema.string(description = "Concise NFT description referencing studio lore, provenance, and edition"),
            "external_url" to Schema.string(description = "Canonical creator or collection URL"),
            "attributes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "trait_type" to Schema.string(description = "Trait category name e.g. Frequency, Division, Rarity, Edition"),
                        "value" to Schema.string(description = "Trait value string"),
                    ),
                ),
                description = "5-7 OpenSea-compatible ERC-721 trait attributes",
            ),
            "rarity_tier" to Schema.string(description = "e.g. Genesis Vault, Sovereign 1/1, Collector Edition"),
        ),
    )

    private fun buildTextConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = metadataSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_METADATA_PRIMARY,
            generationConfig = buildTextConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_METADATA_FALLBACK,
            generationConfig = buildTextConfig(ThinkingLevel.MINIMAL),
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runMetadataWithFallback(
        block: suspend (GenerativeModel, String) -> T,
    ): T {
        try {
            return withTimeout(METADATA_PRIMARY_TIMEOUT_MS) {
                block(primaryTextModel, MODEL_METADATA_PRIMARY)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary $MODEL_METADATA_PRIMARY timed out; failing over to $MODEL_METADATA_FALLBACK", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary $MODEL_METADATA_PRIMARY hit transient error; failing over to $MODEL_METADATA_FALLBACK", e)
        }
        return withTimeout(METADATA_FALLBACK_TIMEOUT_MS) {
            block(fallbackTextModel, MODEL_METADATA_FALLBACK)
        }
    }

    override suspend fun generateArtworkBitmap(prompt: String): Result<Pair<Bitmap, String>> {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter an artwork prompt before generating NFT artwork."))
        }
        return try {
            val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                val response = imageModel.generateContent(cleanPrompt)
                val imagePart = response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                imagePart?.image
            }
            if (bitmap != null) {
                Result.success(bitmap to MODEL_IMAGE_GEN)
            } else {
                Result.failure(
                    IllegalStateException(
                        "Gemini ($MODEL_IMAGE_GEN) returned no ImagePart bitmap for prompt. Verify Blaze billing and App Check attestation.",
                    ),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini image generation failed", e)
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Gemini image generation failed ($MODEL_IMAGE_GEN).",
                    e,
                ),
            )
        }
    }

    override suspend fun generateStructuredMetadataJson(
        name: String,
        collectionName: String,
        conceptPrompt: String,
        creatorAttribution: String,
        ownerAttribution: String,
    ): Result<Pair<JSONObject, String>> {
        val prompt = """
            Generate an OpenSea-standard ERC-721 NFT metadata specification for ANIKA INC.
            Item Name: $name
            Collection: $collectionName
            Creative Concept: $conceptPrompt
            Creator Attribution: $creatorAttribution
            Owner Attribution: $ownerAttribution
            Produce 5-7 crisp traits in `attributes` with distinct `trait_type` and `value` pairs.
        """.trimIndent()
        return try {
            val (rawJson, usedModel) = runMetadataWithFallback { model, modelId ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                val text = sb.toString().trim()
                require(text.isNotBlank()) { "Empty structured metadata response from $modelId" }
                text to modelId
            }
            val parsed = JSONObject(rawJson)
            Result.success(parsed to usedModel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini metadata generation failed", e)
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Gemini structured metadata generation failed.",
                    e,
                ),
            )
        }
    }

    companion object {
        private const val TAG = "NftStudioAiClient"
        const val MODEL_IMAGE_GEN = "gemini-nano-banana-2.1"
        const val MODEL_METADATA_PRIMARY = "gemini-4-hydrogen"
        const val MODEL_METADATA_FALLBACK = "gemini-3.5-flash-lite"
        private const val IMAGE_TIMEOUT_MS = 60_000L
        private const val METADATA_PRIMARY_TIMEOUT_MS = 25_000L
        private const val METADATA_FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )
    }
}

class NftAgentSuiteEngine(
    private val dao: NftAgentDao,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
    private val aiClient: NftStudioAiClient = FirebaseNftStudioAiClient(),
    private val raribleAdapter: RaribleMarketplaceAdapter = DefaultRaribleStubAdapter(),
) {
    val collectionsFlow: Flow<List<NftCollectionEntity>> = dao.observeCollections()
    val draftAssetsFlow: Flow<List<NftDraftAssetEntity>> = dao.observeDraftAssets()
    val gitHubRepoPoliciesFlow: Flow<List<NftGitHubRepoPolicyEntity>> = dao.observeGitHubRepoPolicies()
    val marketplaceConnectorsFlow: Flow<List<NftMarketplaceConnectorEntity>> = dao.observeMarketplaceConnectors()
    val builderConnectorsFlow: Flow<List<NftBuilderConnectorEntity>> = dao.observeBuilderConnectors()
    val auditOperationsFlow: Flow<List<NftAuditOperationEntity>> = dao.observeAuditOperations()

    suspend fun ensureSeeded() {
        val now = System.currentTimeMillis()
        if (dao.getCollectionsOnce().isEmpty()) {
            dao.upsertCollection(
                NftCollectionEntity(
                    id = DEFAULT_COLLECTION_ID,
                    name = "ANIKA Genesis Vault",
                    symbol = "ANIKA",
                    description = "Sovereign ANIKA INC & Garcia Sounds genesis multimedia collection curated for Base Mainnet (Chain ID 8453). Contract deployment and minting remain unexecuted until explicitly signed in Coinbase Wallet.",
                    chainName = "Base",
                    chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                    contractAddress = null,
                    creatorAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                    royaltyBps = 500,
                    standard = "ERC-721",
                    status = "DRAFT",
                    createdAtEpochMs = now,
                ),
            )
        }

        if (dao.getDraftAssetsOnce().isEmpty()) {
            val initialAttrs = JSONArray().apply {
                put(JSONObject().put("trait_type", "Organization").put("value", "ANIKA INCORPORATED"))
                put(JSONObject().put("trait_type", "Catalog Owner").put("value", "Leonard Garcia"))
                put(JSONObject().put("trait_type", "Frequency Reference").put("value", "432 Hz / 528 Hz"))
                put(JSONObject().put("trait_type", "Target Network").put("value", "Base Mainnet (8453)"))
            }
            val initialMetadata = buildCanonicalMetadataJson(
                name = "Anika Sovereign Emblem #001",
                description = "Genesis draft asset inside ANIKA AI NFT Studio. No image rendered or token minted yet.",
                imageRef = "",
                attributes = initialAttrs,
                creatorAttribution = "ANIKA INCORPORATED / Meta Muse",
                ownerAttribution = "Leonard Garcia (${LeonardGarciaRegistry.VALIDATOR_ENS})",
                collectionName = "ANIKA Genesis Vault",
                provenanceSha256 = sha256Hex("draft-anika-genesis-01|DRAFT|432Hz"),
            )
            dao.upsertDraftAsset(
                NftDraftAssetEntity(
                    id = DEFAULT_DRAFT_ID,
                    collectionId = DEFAULT_COLLECTION_ID,
                    name = "Anika Sovereign Emblem #001",
                    description = "Genesis draft asset inside ANIKA AI NFT Studio. No image rendered or token minted yet.",
                    artPrompt = "Obsidian emerald and electric cyan geometric autonomous crest sculpted in dark brushed titanium, 432Hz harmonic wave lines, luxury West Coast architectural lighting, studio key art, 1:1",
                    imageLocalPath = "",
                    imageModelUsed = "Not Generated Yet",
                    attributesJson = initialAttrs.toString(),
                    tokenMetadataJson = initialMetadata.toString(2),
                    provenanceSha256 = sha256Hex("draft-anika-genesis-01|DRAFT|432Hz"),
                    creatorAttribution = "ANIKA INCORPORATED / Meta Muse",
                    ownerAttribution = "Leonard Garcia (${LeonardGarciaRegistry.VALIDATOR_ENS})",
                    mintStatus = "DRAFT",
                    preparedTxTo = null,
                    preparedTxDataHex = null,
                    preparedTxValueWeiHex = null,
                    preparedChainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                    signedTxHash = null,
                    marketplacePublishStatus = "NOT_PUBLISHED",
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now,
                ),
            )
        }

        if (dao.getGitHubRepoPoliciesOnce().isEmpty()) {
            dao.upsertGitHubRepoPolicy(
                NftGitHubRepoPolicyEntity(
                    id = "gh-anika-inc",
                    owner = "leonardggarcia47-cell",
                    repo = "Anika-inc",
                    defaultBranch = "main",
                    installationId = "app-install-pending",
                    authMode = "GITHUB_APP_INSTALLATION",
                    isAllowlisted = true,
                    createdAtEpochMs = now,
                ),
            )
        }

        if (dao.getMarketplaceConnectorsOnce().isEmpty()) {
            dao.upsertMarketplaceConnector(
                NftMarketplaceConnectorEntity(
                    id = "mkt-opensea",
                    providerKey = "OPENSEA",
                    displayName = "OpenSea API v2",
                    docsUrl = "https://docs.opensea.io",
                    apiBaseUrl = "https://api.opensea.io/api/v2",
                    supportedChainsCsv = "Base,Ethereum,Polygon,Arbitrum,Optimism",
                    adapterStatus = "CREDENTIALS_REQUIRED",
                    capabilitiesCsv = "Collection Discovery,NFT Lookup,Drop Mint Tx Prep",
                    lastDiscoverySummary = "Not queried yet. Collection endpoints require an OpenSea API v2 key (`x-api-key`).",
                    lastCheckedEpochMs = now,
                ),
            )
            dao.upsertMarketplaceConnector(
                NftMarketplaceConnectorEntity(
                    id = "mkt-magic-eden",
                    providerKey = "MAGIC_EDEN",
                    displayName = "Magic Eden Multi-Chain API",
                    docsUrl = "https://docs.magiceden.io",
                    apiBaseUrl = "https://api-mainnet.magiceden.dev/v2",
                    supportedChainsCsv = "Base,Ethereum,Polygon,Solana,Bitcoin",
                    adapterStatus = "LIVE_DISCOVERY_READY",
                    capabilitiesCsv = "Marketplace Discovery,Supported Chain Metadata",
                    lastDiscoverySummary = "Ready for live HTTP collection discovery against Magic Eden public endpoints.",
                    lastCheckedEpochMs = now,
                ),
            )
            dao.upsertMarketplaceConnector(
                NftMarketplaceConnectorEntity(
                    id = "mkt-rarible",
                    providerKey = "RARIBLE",
                    displayName = "Rarible Protocol Adapter",
                    docsUrl = "https://docs.rarible.org",
                    apiBaseUrl = "https://api.rarible.org/v0.1",
                    supportedChainsCsv = "Ethereum,Base,Polygon,Tezos",
                    adapterStatus = raribleAdapter.implementationStatus,
                    capabilitiesCsv = "Interface Contract Ready (Future Implementation)",
                    lastDiscoverySummary = "Typed Kotlin connector interface (`RaribleMarketplaceAdapter`) staged for future API key binding.",
                    lastCheckedEpochMs = now,
                ),
            )
        }

        if (dao.getBuilderConnectorsOnce().isEmpty()) {
            val utcNow = Instant.now().toString()
            listOf(
                NftBuilderConnectorEntity(
                    id = "conn-github-app",
                    connectorName = "GitHub App Installation Agent",
                    category = "VCS_AGENT",
                    endpointOrPackage = "https://api.github.com",
                    authModel = "GitHub App Short-Lived Installation Token (Zero PAT Pasting)",
                    status = "REQUIRES_API_KEY",
                    isEnabled = true,
                    lastPingUtc = utcNow,
                ),
                NftBuilderConnectorEntity(
                    id = "conn-opensea-mcp",
                    connectorName = "OpenSea MCP & API v2 Connector",
                    category = "MARKETPLACE_MCP",
                    endpointOrPackage = "https://api.opensea.io/api/v2",
                    authModel = "OpenSea API Key (`x-api-key`) + Docs MCP",
                    status = "REQUIRES_API_KEY",
                    isEnabled = true,
                    lastPingUtc = utcNow,
                ),
                NftBuilderConnectorEntity(
                    id = "conn-coinbase-wallet",
                    connectorName = "Coinbase Self-Custody Wallet SDK",
                    category = "WALLET_SIGNING",
                    endpointOrPackage = "org.toshi (Base Chain ID 8453)",
                    authModel = "External Wallet Signature Delegation (Zero Private Keys Stored)",
                    status = "READY",
                    isEnabled = true,
                    lastPingUtc = utcNow,
                ),
                NftBuilderConnectorEntity(
                    id = "conn-gemini-nft-studio",
                    connectorName = "Gemini NFT Studio (Nano Banana 2.1 + 4 Hydrogen)",
                    category = "AI_IMAGE_GEN",
                    endpointOrPackage = "Firebase.ai (App Check Attested)",
                    authModel = "Firebase App Check (No User API Key Required)",
                    status = "READY",
                    isEnabled = true,
                    lastPingUtc = utcNow,
                ),
                NftBuilderConnectorEntity(
                    id = "conn-magic-eden",
                    connectorName = "Magic Eden Multi-Chain Discovery",
                    category = "MARKETPLACE_MCP",
                    endpointOrPackage = "https://api-mainnet.magiceden.dev/v2",
                    authModel = "Public Discovery Read / Bearer Optional",
                    status = "READY",
                    isEnabled = true,
                    lastPingUtc = utcNow,
                ),
                NftBuilderConnectorEntity(
                    id = "conn-rarible-stub",
                    connectorName = "Rarible Protocol Adapter",
                    category = "MARKETPLACE_MCP",
                    endpointOrPackage = "https://api.rarible.org/v0.1",
                    authModel = "Kotlin Interface Stub (Future Implementation)",
                    status = "INTERFACE_STUB",
                    isEnabled = false,
                    lastPingUtc = utcNow,
                ),
            ).forEach { dao.upsertBuilderConnector(it) }
        }

        if (dao.getAuditOperationsOnce().isEmpty()) {
            dao.insertAuditOperation(
                NftAuditOperationEntity(
                    id = "audit-nft-init",
                    draftId = DEFAULT_DRAFT_ID,
                    operationType = "STUDIO_INITIALIZED",
                    actorAgent = "ANIKA AI NFT Agent",
                    networkOrPlatform = "Base (Chain ID 8453)",
                    status = "COMPLETED",
                    txOrPrReference = "DRAFT_ONLY",
                    detailSummary = "ANIKA AI NFT Agent Suite seeded in Room v22. No NFT minted, deployed, or published yet.",
                    timestampEpochMs = now,
                ),
            )
        }
    }

    suspend fun createCollection(
        name: String,
        symbol: String,
        description: String,
        chainName: String,
        chainId: Long,
        royaltyBps: Int,
        standard: String,
    ): NftCollectionEntity {
        val now = System.currentTimeMillis()
        val item = NftCollectionEntity(
            id = "col-${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "ANIKA Custom Collection" },
            symbol = symbol.trim().uppercase(Locale.US).ifBlank { "ANIKA" }.take(10),
            description = description.trim().ifBlank { "Created inside ANIKA AI NFT Studio." },
            chainName = chainName.trim().ifBlank { "Base" },
            chainId = chainId,
            contractAddress = null,
            creatorAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            royaltyBps = royaltyBps.coerceIn(0, 2500),
            standard = if (standard == "ERC-1155") "ERC-1155" else "ERC-721",
            status = "DRAFT",
            createdAtEpochMs = now,
        )
        dao.upsertCollection(item)
        dao.insertAuditOperation(
            NftAuditOperationEntity(
                id = "audit-${UUID.randomUUID().toString().take(8)}",
                draftId = null,
                operationType = "COLLECTION_CREATED",
                actorAgent = "ANIKA AI NFT Studio",
                networkOrPlatform = "${item.chainName} (${item.chainId})",
                status = "COMPLETED",
                txOrPrReference = item.id,
                detailSummary = "Created local draft collection '${item.name}' (${item.symbol}, ${item.standard}). Contract not yet deployed.",
                timestampEpochMs = now,
            ),
        )
        return item
    }

    suspend fun createDraftAsset(
        collectionId: String,
        name: String,
        artPrompt: String,
        creatorAttribution: String,
        ownerAttribution: String,
    ): NftDraftAssetEntity {
        val now = System.currentTimeMillis()
        val id = "draft-${UUID.randomUUID().toString().take(8)}"
        val collection = dao.getCollectionsOnce().firstOrNull { it.id == collectionId }
        val attrs = JSONArray().apply {
            put(JSONObject().put("trait_type", "Organization").put("value", "ANIKA INCORPORATED"))
            put(JSONObject().put("trait_type", "Network").put("value", collection?.chainName ?: "Base"))
        }
        val cleanName = name.trim().ifBlank { "ANIKA Untitled Edition" }
        val cleanPrompt = artPrompt.trim().ifBlank { "Futuristic dark emerald obsidian crest for $cleanName" }
        val creator = creatorAttribution.trim().ifBlank { "ANIKA INCORPORATED / Meta Muse" }
        val owner = ownerAttribution.trim().ifBlank { "Leonard Garcia (${LeonardGarciaRegistry.VALIDATOR_ENS})" }
        val digest = sha256Hex("$id|$cleanName|$creator|$owner|$cleanPrompt")
        val metadata = buildCanonicalMetadataJson(
            name = cleanName,
            description = "Studio draft for ${collection?.name ?: "ANIKA Vault"}. Pending Gemini artwork & metadata.",
            imageRef = "",
            attributes = attrs,
            creatorAttribution = creator,
            ownerAttribution = owner,
            collectionName = collection?.name ?: "ANIKA Genesis Vault",
            provenanceSha256 = digest,
        )
        val draft = NftDraftAssetEntity(
            id = id,
            collectionId = collectionId,
            name = cleanName,
            description = "Studio draft for ${collection?.name ?: "ANIKA Vault"}. Pending Gemini artwork & metadata.",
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
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )
        dao.upsertDraftAsset(draft)
        return draft
    }

    suspend fun generateArtworkForDraft(
        context: Context,
        draftId: String,
        promptOverride: String,
    ): Result<NftDraftAssetEntity> {
        val draft = dao.getDraftAssetsOnce().firstOrNull { it.id == draftId }
            ?: return Result.failure(IllegalArgumentException("Draft '$draftId' not found."))
        val activePrompt = promptOverride.trim().ifBlank { draft.artPrompt }
        val genResult = aiClient.generateArtworkBitmap(activePrompt)
        val now = System.currentTimeMillis()
        if (genResult.isFailure) {
            val err = genResult.exceptionOrNull()!!
            dao.insertAuditOperation(
                NftAuditOperationEntity(
                    id = "audit-${UUID.randomUUID().toString().take(8)}",
                    draftId = draftId,
                    operationType = "ART_GENERATION",
                    actorAgent = "Gemini (${FirebaseNftStudioAiClient.MODEL_IMAGE_GEN})",
                    networkOrPlatform = "Firebase AI Logic",
                    status = "FAILED",
                    txOrPrReference = "NONE",
                    detailSummary = err.localizedMessage ?: "Gemini artwork generation failed",
                    timestampEpochMs = now,
                ),
            )
            return Result.failure(err)
        }

        val (bitmap, modelUsed) = genResult.getOrThrow()
        val savedPath = withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "nft_art").apply { mkdirs() }
            val outFile = File(dir, "$draftId-${now}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                fos.flush()
            }
            outFile.absolutePath
        }
        val imageBytesDigest = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = File(savedPath).readBytes()
                sha256HexBytes(bytes)
            }.getOrDefault(sha256Hex("$draftId|$savedPath|$now"))
        }

        val updated = draft.copy(
            artPrompt = activePrompt,
            imageLocalPath = savedPath,
            imageModelUsed = modelUsed,
            provenanceSha256 = imageBytesDigest,
            updatedAtEpochMs = now,
        )
        dao.upsertDraftAsset(updated)
        dao.insertAuditOperation(
            NftAuditOperationEntity(
                id = "audit-${UUID.randomUUID().toString().take(8)}",
                draftId = draftId,
                operationType = "ART_GENERATION",
                actorAgent = "Gemini ($modelUsed)",
                networkOrPlatform = "Firebase AI Logic",
                status = "COMPLETED",
                txOrPrReference = savedPath,
                detailSummary = "Rendered 1:1 studio artwork via $modelUsed and recorded SHA-256 provenance ${imageBytesDigest.take(12)}...",
                timestampEpochMs = now,
            ),
        )
        return Result.success(updated)
    }

    suspend fun generateMetadataForDraft(
        draftId: String,
        conceptOverride: String,
    ): Result<NftDraftAssetEntity> {
        val draft = dao.getDraftAssetsOnce().firstOrNull { it.id == draftId }
            ?: return Result.failure(IllegalArgumentException("Draft '$draftId' not found."))
        val collection = dao.getCollectionsOnce().firstOrNull { it.id == draft.collectionId }
        val concept = conceptOverride.trim().ifBlank { draft.artPrompt }
        val result = aiClient.generateStructuredMetadataJson(
            name = draft.name,
            collectionName = collection?.name ?: "ANIKA Genesis Vault",
            conceptPrompt = concept,
            creatorAttribution = draft.creatorAttribution,
            ownerAttribution = draft.ownerAttribution,
        )
        val now = System.currentTimeMillis()
        if (result.isFailure) {
            val err = result.exceptionOrNull()!!
            dao.insertAuditOperation(
                NftAuditOperationEntity(
                    id = "audit-${UUID.randomUUID().toString().take(8)}",
                    draftId = draftId,
                    operationType = "METADATA_GENERATION",
                    actorAgent = "Gemini Metadata Agent",
                    networkOrPlatform = "Firebase AI Logic",
                    status = "FAILED",
                    txOrPrReference = "NONE",
                    detailSummary = err.localizedMessage ?: "Metadata generation failed",
                    timestampEpochMs = now,
                ),
            )
            return Result.failure(err)
        }

        val (aiJson, usedModel) = result.getOrThrow()
        val generatedName = aiJson.optString("name").ifBlank { draft.name }
        val generatedDesc = aiJson.optString("description").ifBlank { draft.description }
        val attrs = aiJson.optJSONArray("attributes") ?: JSONArray()
        val tier = aiJson.optString("rarity_tier")
        if (tier.isNotBlank()) {
            attrs.put(JSONObject().put("trait_type", "Rarity Tier").put("value", tier))
        }
        val imageRef = if (draft.imageLocalPath.isNotBlank()) "file://${draft.imageLocalPath}" else ""
        val canonicalJson = buildCanonicalMetadataJson(
            name = generatedName,
            description = generatedDesc,
            imageRef = imageRef,
            attributes = attrs,
            creatorAttribution = draft.creatorAttribution,
            ownerAttribution = draft.ownerAttribution,
            collectionName = collection?.name ?: "ANIKA Genesis Vault",
            provenanceSha256 = draft.provenanceSha256,
        )
        val updated = draft.copy(
            name = generatedName,
            description = generatedDesc,
            attributesJson = attrs.toString(),
            tokenMetadataJson = canonicalJson.toString(2),
            mintStatus = if (draft.mintStatus == "MINTED") "MINTED" else "METADATA_GENERATED",
            updatedAtEpochMs = now,
        )
        dao.upsertDraftAsset(updated)
        dao.insertAuditOperation(
            NftAuditOperationEntity(
                id = "audit-${UUID.randomUUID().toString().take(8)}",
                draftId = draftId,
                operationType = "METADATA_GENERATION",
                actorAgent = "Gemini ($usedModel)",
                networkOrPlatform = "ERC-721 / OpenSea Schema",
                status = "COMPLETED",
                txOrPrReference = draftId,
                detailSummary = "Generated ERC-721 traits & canonical metadata JSON (${attrs.length()} attributes) via $usedModel.",
                timestampEpochMs = now,
            ),
        )
        return Result.success(updated)
    }

    suspend fun upsertGitHubRepoPolicy(
        owner: String,
        repo: String,
        defaultBranch: String,
        installationId: String,
        isAllowlisted: Boolean,
    ): NftGitHubRepoPolicyEntity {
        val cleanOwner = owner.trim().ifBlank { "leonardggarcia47-cell" }
        val cleanRepo = repo.trim().ifBlank { "Anika-inc" }
        val policy = NftGitHubRepoPolicyEntity(
            id = "gh-${cleanOwner.lowercase(Locale.US)}-${cleanRepo.lowercase(Locale.US)}",
            owner = cleanOwner,
            repo = cleanRepo,
            defaultBranch = defaultBranch.trim().ifBlank { "main" },
            installationId = installationId.trim().ifBlank { "app-install-pending" },
            authMode = "GITHUB_APP_INSTALLATION",
            isAllowlisted = isAllowlisted,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsertGitHubRepoPolicy(policy)
        return policy
    }

    suspend fun toggleGitHubAllowlist(policyId: String) {
        val existing = dao.getGitHubRepoPoliciesOnce().firstOrNull { it.id == policyId } ?: return
        dao.upsertGitHubRepoPolicy(existing.copy(isAllowlisted = !existing.isAllowlisted))
    }

    suspend fun prepareOrExecuteGitHubPr(
        draftId: String,
        owner: String,
        repo: String,
        installationTokenOptional: String? = null,
    ): Result<GitHubPrJobOutcome> {
        val now = System.currentTimeMillis()
        val cleanOwner = owner.trim()
        val cleanRepo = repo.trim()
        val policy = dao.getGitHubRepoPoliciesOnce().firstOrNull {
            it.owner.equals(cleanOwner, ignoreCase = true) && it.repo.equals(cleanRepo, ignoreCase = true)
        }
        val branchName = "nft/metadata-$draftId"
        val filePath = "metadata/nfts/$draftId.json"

        if (policy == null || !policy.isAllowlisted) {
            val msg = "Repository '$cleanOwner/$cleanRepo' is NOT on the allowlist. Agent publishing denied by policy."
            dao.insertAuditOperation(
                NftAuditOperationEntity(
                    id = "audit-${UUID.randomUUID().toString().take(8)}",
                    draftId = draftId,
                    operationType = "GITHUB_PR_JOB",
                    actorAgent = "ANIKA GitHub App Agent",
                    networkOrPlatform = "GitHub ($cleanOwner/$cleanRepo)",
                    status = "DENIED_BY_ALLOWLIST",
                    txOrPrReference = branchName,
                    detailSummary = msg,
                    timestampEpochMs = now,
                ),
            )
            return Result.failure(SecurityException(msg))
        }

        val draft = dao.getDraftAssetsOnce().firstOrNull { it.id == draftId }
            ?: return Result.failure(IllegalArgumentException("Draft '$draftId' not found."))

        val prPreview = JSONObject().apply {
            put("auth_mode", policy.authMode)
            put("installation_id", policy.installationId)
            put("target_repo", "$cleanOwner/$cleanRepo")
            put("base_branch", policy.defaultBranch)
            put("feature_branch", branchName)
            put("commit_file_path", filePath)
            put("pr_title", "feat(nft): add ERC-721 metadata for ${draft.name}")
            put("provenance_sha256", draft.provenanceSha256)
            put("metadata_json", runCatching { JSONObject(draft.tokenMetadataJson) }.getOrDefault(draft.tokenMetadataJson))
        }.toString(2)

        val cleanInstallToken = installationTokenOptional?.trim().orEmpty()
        if (cleanInstallToken.isBlank()) {
            val honestMsg = "GitHub App installation credentials are not configured on-device. PR payload staged locally without fabricating a remote commit or PR."
            dao.insertAuditOperation(
                NftAuditOperationEntity(
                    id = "audit-${UUID.randomUUID().toString().take(8)}",
                    draftId = draftId,
                    operationType = "GITHUB_PR_JOB",
                    actorAgent = "ANIKA GitHub App Agent",
                    networkOrPlatform = "GitHub ($cleanOwner/$cleanRepo)",
                    status = "BLOCKED_MISSING_CREDENTIALS",
                    txOrPrReference = branchName,
                    detailSummary = honestMsg,
                    timestampEpochMs = now,
                ),
            )
            return Result.success(
                GitHubPrJobOutcome(
                    status = "BLOCKED_MISSING_CREDENTIALS",
                    branchName = branchName,
                    filePath = filePath,
                    prUrlOrReference = "LOCAL_STAGED_ONLY",
                    stagedPayloadPreview = prPreview,
                    detailMessage = honestMsg,
                ),
            )
        }

        return withContext(Dispatchers.IO) {
            try {
                val baseRefUrl = "https://api.github.com/repos/$cleanOwner/$cleanRepo/git/ref/heads/${policy.defaultBranch}"
                val refReq = Request.Builder()
                    .url(baseRefUrl)
                    .header("Accept", "application/vnd.github+json")
                    .header("Authorization", "Bearer $cleanInstallToken")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .get()
                    .build()
                val (refCode, refBody) = httpClient.newCall(refReq).execute().use { resp ->
                    resp.code to (resp.body?.string().orEmpty())
                }
                if (refCode !in 200..299) {
                    val errSummary = "GitHub ref lookup failed (HTTP $refCode): ${refBody.take(180)}"
                    dao.insertAuditOperation(
                        NftAuditOperationEntity(
                            id = "audit-${UUID.randomUUID().toString().take(8)}",
                            draftId = draftId,
                            operationType = "GITHUB_PR_JOB",
                            actorAgent = "ANIKA GitHub App Agent",
                            networkOrPlatform = "GitHub ($cleanOwner/$cleanRepo)",
                            status = "FAILED",
                            txOrPrReference = branchName,
                            detailSummary = errSummary,
                            timestampEpochMs = System.currentTimeMillis(),
                        ),
                    )
                    return@withContext Result.failure(IllegalStateException(errSummary))
                }
                val baseSha = JSONObject(refBody).getJSONObject("object").getString("sha")
                val createRefPayload = JSONObject().put("ref", "refs/heads/$branchName").put("sha", baseSha).toString()
                val createRefReq = Request.Builder()
                    .url("https://api.github.com/repos/$cleanOwner/$cleanRepo/git/refs")
                    .header("Accept", "application/vnd.github+json")
                    .header("Authorization", "Bearer $cleanInstallToken")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .post(createRefPayload.toRequestBody(JSON_MEDIA_TYPE))
                    .build()
                httpClient.newCall(createRefReq).execute().close()

                val b64Content = android.util.Base64.encodeToString(
                    draft.tokenMetadataJson.toByteArray(Charsets.UTF_8),
                    android.util.Base64.NO_WRAP,
                )
                val commitPayload = JSONObject()
                    .put("message", "chore(nft): commit metadata for ${draft.name}")
                    .put("content", b64Content)
                    .put("branch", branchName)
                    .toString()
                val putFileReq = Request.Builder()
                    .url("https://api.github.com/repos/$cleanOwner/$cleanRepo/contents/$filePath")
                    .header("Accept", "application/vnd.github+json")
                    .header("Authorization", "Bearer $cleanInstallToken")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .put(commitPayload.toRequestBody(JSON_MEDIA_TYPE))
                    .build()
                val (putCode, putBody) = httpClient.newCall(putFileReq).execute().use { it.code to (it.body?.string().orEmpty()) }
                if (putCode !in 200..299) {
                    val errSummary = "GitHub commit failed (HTTP $putCode): ${putBody.take(180)}"
                    dao.insertAuditOperation(
                        NftAuditOperationEntity(
                            id = "audit-${UUID.randomUUID().toString().take(8)}",
                            draftId = draftId,
                            operationType = "GITHUB_PR_JOB",
                            actorAgent = "ANIKA GitHub App Agent",
                            networkOrPlatform = "GitHub ($cleanOwner/$cleanRepo)",
                            status = "FAILED",
                            txOrPrReference = branchName,
                            detailSummary = errSummary,
                            timestampEpochMs = System.currentTimeMillis(),
                        ),
                    )
                    return@withContext Result.failure(IllegalStateException(errSummary))
                }

                val prPayload = JSONObject()
                    .put("title", "feat(nft): ${draft.name} ERC-721 metadata")
                    .put("head", branchName)
                    .put("base", policy.defaultBranch)
                    .put("body", "Generated by ANIKA AI NFT Agent Suite.\nProvenance SHA-256: `${draft.provenanceSha256}`")
                    .toString()
                val prReq = Request.Builder()
                    .url("https://api.github.com/repos/$cleanOwner/$cleanRepo/pulls")
                    .header("Accept", "application/vnd.github+json")
                    .header("Authorization", "Bearer $cleanInstallToken")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .post(prPayload.toRequestBody(JSON_MEDIA_TYPE))
                    .build()
                val (prCode, prBody) = httpClient.newCall(prReq).execute().use { it.code to (it.body?.string().orEmpty()) }
                if (prCode !in 200..299) {
                    val errSummary = "GitHub PR creation failed (HTTP $prCode): ${prBody.take(180)}"
                    dao.insertAuditOperation(
                        NftAuditOperationEntity(
                            id = "audit-${UUID.randomUUID().toString().take(8)}",
                            draftId = draftId,
                            operationType = "GITHUB_PR_JOB",
                            actorAgent = "ANIKA GitHub App Agent",
                            networkOrPlatform = "GitHub ($cleanOwner/$cleanRepo)",
                            status = "FAILED",
                            txOrPrReference = branchName,
                            detailSummary = errSummary,
                            timestampEpochMs = System.currentTimeMillis(),
                        ),
                    )
                    return@withContext Result.failure(IllegalStateException(errSummary))
                }

                val prUrl = JSONObject(prBody).optString("html_url").ifBlank { "pr-http-$prCode" }
                dao.upsertDraftAsset(
                    draft.copy(
                        marketplacePublishStatus = "PR_DRAFT_CREATED",
                        updatedAtEpochMs = System.currentTimeMillis(),
                    ),
                )
                dao.insertAuditOperation(
                    NftAuditOperationEntity(
                        id = "audit-${UUID.randomUUID().toString().take(8)}",
                        draftId = draftId,
                        operationType = "GITHUB_PR_JOB",
                        actorAgent = "ANIKA GitHub App Agent",
                        networkOrPlatform = "GitHub ($cleanOwner/$cleanRepo)",
                        status = "COMPLETED",
                        txOrPrReference = prUrl,
                        detailSummary = "Opened PR via GitHub App installation token on branch $branchName.",
                        timestampEpochMs = System.currentTimeMillis(),
                    ),
                )
                Result.success(
                    GitHubPrJobOutcome(
                        status = "COMPLETED",
                        branchName = branchName,
                        filePath = filePath,
                        prUrlOrReference = prUrl,
                        stagedPayloadPreview = prPreview,
                        detailMessage = "Opened live GitHub PR: $prUrl",
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "GitHub App request failed"
                dao.insertAuditOperation(
                    NftAuditOperationEntity(
                        id = "audit-${UUID.randomUUID().toString().take(8)}",
                        draftId = draftId,
                        operationType = "GITHUB_PR_JOB",
                        actorAgent = "ANIKA GitHub App Agent",
                        networkOrPlatform = "GitHub ($cleanOwner/$cleanRepo)",
                        status = "FAILED",
                        txOrPrReference = branchName,
                        detailSummary = msg,
                        timestampEpochMs = System.currentTimeMillis(),
                    ),
                )
                Result.failure(IllegalStateException(msg, e))
            }
        }
    }

    suspend fun runMarketplaceDiscovery(
        providerKey: String,
        slugOrQuery: String,
        optionalApiKey: String? = null,
    ): Result<NftMarketplaceConnectorEntity> {
        val existing = dao.getMarketplaceConnectorsOnce().firstOrNull { it.providerKey == providerKey }
            ?: return Result.failure(IllegalArgumentException("Unknown marketplace provider: $providerKey"))
        val now = System.currentTimeMillis()
        val cleanSlug = slugOrQuery.trim().ifBlank { "anika-inc" }

        if (providerKey == "RARIBLE") {
            val res = raribleAdapter.probeCollection(cleanSlug)
            val errMsg = res.exceptionOrNull()?.localizedMessage ?: "Rarible adapter stub invoked."
            val updated = existing.copy(
                adapterStatus = raribleAdapter.implementationStatus,
                lastDiscoverySummary = errMsg,
                lastCheckedEpochMs = now,
            )
            dao.upsertMarketplaceConnector(updated)
            dao.insertAuditOperation(
                NftAuditOperationEntity(
                    id = "audit-${UUID.randomUUID().toString().take(8)}",
                    draftId = null,
                    operationType = "MARKETPLACE_DISCOVERY",
                    actorAgent = "ANIKA Marketplace Connector",
                    networkOrPlatform = "Rarible (${raribleAdapter.docsUrl})",
                    status = "BLOCKED_MISSING_CREDENTIALS",
                    txOrPrReference = raribleAdapter.implementationStatus,
                    detailSummary = errMsg,
                    timestampEpochMs = now,
                ),
            )
            return Result.success(updated)
        }

        return withContext(Dispatchers.IO) {
            try {
                val reqBuilder = Request.Builder()
                    .header("Accept", "application/json")
                if (providerKey == "OPENSEA") {
                    reqBuilder.url("https://api.opensea.io/api/v2/collections/$cleanSlug")
                    optionalApiKey?.trim()?.takeIf { it.isNotEmpty() }?.let { key ->
                        reqBuilder.header("x-api-key", key)
                    }
                } else {
                    reqBuilder.url("https://api-mainnet.magiceden.dev/v2/collections?offset=0&limit=3")
                }

                val (code, body) = httpClient.newCall(reqBuilder.get().build()).execute().use { resp ->
                    resp.code to (resp.body?.string().orEmpty())
                }

                val newStatus: String
                val summary: String
                if (code in 200..299) {
                    newStatus = "LIVE_DISCOVERY_READY"
                    summary = if (providerKey == "OPENSEA") {
                        val obj = runCatching { JSONObject(body) }.getOrNull()
                        val colName = obj?.optString("name").orEmpty().ifBlank { cleanSlug }
                        val supply = obj?.optInt("total_supply", 0) ?: 0
                        "HTTP $code OpenSea v2 live response: Collection '$colName' (supply=$supply)."
                    } else {
                        val arr = runCatching { JSONArray(body) }.getOrNull()
                        val names = buildList {
                            if (arr != null) {
                                for (i in 0 until minOf(3, arr.length())) {
                                    add(arr.getJSONObject(i).optString("symbol").ifBlank { "collection-$i" })
                                }
                            }
                        }
                        "HTTP $code Magic Eden live response: sample collections [${names.joinToString()}]."
                    }
                } else if (code == 401 || code == 403) {
                    newStatus = "CREDENTIALS_REQUIRED"
                    summary = "HTTP $code from $providerKey: API key required for live discovery (${existing.docsUrl})."
                } else {
                    newStatus = existing.adapterStatus
                    summary = "HTTP $code from $providerKey (${body.take(140).ifBlank { "empty body" }})."
                }

                val updated = existing.copy(
                    adapterStatus = newStatus,
                    lastDiscoverySummary = summary,
                    lastCheckedEpochMs = now,
                )
                dao.upsertMarketplaceConnector(updated)
                dao.insertAuditOperation(
                    NftAuditOperationEntity(
                        id = "audit-${UUID.randomUUID().toString().take(8)}",
                        draftId = null,
                        operationType = "MARKETPLACE_DISCOVERY",
                        actorAgent = "ANIKA Marketplace Connector",
                        networkOrPlatform = existing.displayName,
                        status = if (code in 200..299) "COMPLETED" else "BLOCKED_MISSING_CREDENTIALS",
                        txOrPrReference = "HTTP_$code",
                        detailSummary = summary,
                        timestampEpochMs = now,
                    ),
                )
                Result.success(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = "Live HTTP check failed for $providerKey: ${e.localizedMessage ?: "Network unreachable"}"
                val updated = existing.copy(
                    lastDiscoverySummary = msg,
                    lastCheckedEpochMs = now,
                )
                dao.upsertMarketplaceConnector(updated)
                dao.insertAuditOperation(
                    NftAuditOperationEntity(
                        id = "audit-${UUID.randomUUID().toString().take(8)}",
                        draftId = null,
                        operationType = "MARKETPLACE_DISCOVERY",
                        actorAgent = "ANIKA Marketplace Connector",
                        networkOrPlatform = existing.displayName,
                        status = "FAILED",
                        txOrPrReference = "NETWORK_ERR",
                        detailSummary = msg,
                        timestampEpochMs = now,
                    ),
                )
                Result.success(updated)
            }
        }
    }

    suspend fun toggleBuilderConnector(connectorId: String) {
        val existing = dao.getBuilderConnectorsOnce().firstOrNull { it.id == connectorId } ?: return
        dao.upsertBuilderConnector(
            existing.copy(
                isEnabled = !existing.isEnabled,
                lastPingUtc = Instant.now().toString(),
            ),
        )
    }

    /**
     * Prepares an unsigned ERC-721 safeMint(address to, string uri) transaction for Coinbase Wallet
     * delegation on Base Mainnet (Chain ID 8453). Never receives, generates, or stores private keys,
     * and never marks the NFT as minted until Coinbase Wallet returns a live tx hash.
     */
    suspend fun prepareMintTransaction(
        draftId: String,
        contractAddress: String,
        recipientAddress: String,
        mintPriceEth: String,
        chainId: Long = LeonardGarciaRegistry.BASE_CHAIN_ID,
    ): Result<NftDraftAssetEntity> {
        val cleanContract = contractAddress.trim()
        val cleanRecipient = recipientAddress.trim()
        if (!EVM_ADDRESS_REGEX.matches(cleanContract)) {
            return Result.failure(IllegalArgumentException("Enter a valid 0x40-hex deployed ERC-721 contract address on Base (Chain ID $chainId)."))
        }
        if (!EVM_ADDRESS_REGEX.matches(cleanRecipient)) {
            return Result.failure(IllegalArgumentException("Enter a valid 0x recipient wallet address."))
        }
        val weiHex = runCatching { ethToWeiHex(mintPriceEth) }.getOrElse {
            return Result.failure(IllegalArgumentException("Invalid ETH mint value: $mintPriceEth"))
        }
        val draft = dao.getDraftAssetsOnce().firstOrNull { it.id == draftId }
            ?: return Result.failure(IllegalArgumentException("Draft '$draftId' not found."))

        val tokenUri = "https://anika.inc/nft/metadata/${draft.id}.json?sha256=${draft.provenanceSha256.take(16)}"
        val calldata = if (draft.tokenStandard == "ERC-1155") {
            val supplyAmt = draft.tokenIdOrSupply.toLongOrNull() ?: 1L
            encodeErc1155MintCalldata(cleanRecipient, tokenId = 1L, amount = supplyAmt)
        } else {
            encodeSafeMintCalldata(cleanRecipient, tokenUri)
        }
        val now = System.currentTimeMillis()
        val updated = draft.copy(
            mintStatus = "TX_PREPARED",
            preparedTxTo = cleanContract,
            preparedTxDataHex = calldata,
            preparedTxValueWeiHex = weiHex,
            preparedChainId = chainId,
            updatedAtEpochMs = now,
        )
        dao.upsertDraftAsset(updated)
        dao.insertAuditOperation(
            NftAuditOperationEntity(
                id = "audit-${UUID.randomUUID().toString().take(8)}",
                draftId = draftId,
                operationType = "WALLET_TX_PREPARED",
                actorAgent = "ANIKA Mint Tx Builder",
                networkOrPlatform = "Base (Chain ID $chainId)",
                status = "PREPARED_AWAITING_WALLET",
                txOrPrReference = cleanContract,
                detailSummary = "Prepared unsigned safeMint tx (value=$weiHex, ${calldata.length} hex chars). Private keys are NEVER held by agent; awaiting Coinbase Wallet user signature.",
                timestampEpochMs = now,
            ),
        )
        return Result.success(updated)
    }

    suspend fun recordWalletMintResult(
        draftId: String,
        txHashOrNull: String?,
        errorOrNull: String?,
    ) {
        val now = System.currentTimeMillis()
        val draft = dao.getDraftAssetsOnce().firstOrNull { it.id == draftId } ?: return
        if (!txHashOrNull.isNullOrBlank()) {
            dao.upsertDraftAsset(
                draft.copy(
                    mintStatus = "MINTED",
                    signedTxHash = txHashOrNull,
                    updatedAtEpochMs = now,
                ),
            )
            dao.insertAuditOperation(
                NftAuditOperationEntity(
                    id = "audit-${UUID.randomUUID().toString().take(8)}",
                    draftId = draftId,
                    operationType = "WALLET_SIGN_SUBMITTED",
                    actorAgent = "Coinbase Wallet (org.toshi)",
                    networkOrPlatform = "Base (Chain ID ${draft.preparedChainId})",
                    status = "COMPLETED",
                    txOrPrReference = txHashOrNull,
                    detailSummary = "Signed and submitted via user self-custody Coinbase Wallet. TxHash=$txHashOrNull",
                    timestampEpochMs = now,
                ),
            )
        } else {
            dao.insertAuditOperation(
                NftAuditOperationEntity(
                    id = "audit-${UUID.randomUUID().toString().take(8)}",
                    draftId = draftId,
                    operationType = "WALLET_SIGN_SUBMITTED",
                    actorAgent = "Coinbase Wallet (org.toshi)",
                    networkOrPlatform = "Base (Chain ID ${draft.preparedChainId})",
                    status = "FAILED",
                    txOrPrReference = "NOT_SIGNED",
                    detailSummary = errorOrNull ?: "Coinbase Wallet signing was cancelled or wallet app not installed.",
                    timestampEpochMs = now,
                ),
            )
        }
    }

    private fun buildCanonicalMetadataJson(
        name: String,
        description: String,
        imageRef: String,
        attributes: JSONArray,
        creatorAttribution: String,
        ownerAttribution: String,
        collectionName: String,
        provenanceSha256: String,
    ): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("image", imageRef)
            put("external_url", "https://basescan.org/address/${LeonardGarciaRegistry.VALIDATOR_ADDRESS}")
            put("collection", collectionName)
            put("attributes", attributes)
            put(
                "provenance",
                JSONObject()
                    .put("creator_attribution", creatorAttribution)
                    .put("owner_attribution", ownerAttribution)
                    .put("sha256", provenanceSha256)
                    .put("standard", "ERC-721")
                    .put("target_chain_id", LeonardGarciaRegistry.BASE_CHAIN_ID),
            )
        }
    }

    companion object {
        const val DEFAULT_COLLECTION_ID = "col-anika-nexus-base"
        const val DEFAULT_DRAFT_ID = "draft-anika-genesis-01"
        private val EVM_ADDRESS_REGEX = Regex("^0x[0-9a-fA-F]{40}$")
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun sha256Hex(input: String): String = sha256HexBytes(input.toByteArray(Charsets.UTF_8))

        fun sha256HexBytes(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return digest.joinToString("") { "%02x".format(it) }
        }

        fun ethToWeiHex(ethAmount: String): String {
            val clean = ethAmount.trim().ifBlank { "0" }
            val bd = BigDecimal(clean)
            require(bd >= BigDecimal.ZERO) { "ETH amount cannot be negative" }
            val wei = bd.multiply(BigDecimal("1000000000000000000")).toBigInteger()
            return "0x" + wei.toString(16)
        }

        /**
         * ABI-encodes safeMint(address to, string uri) -> selector 0xd204c45e
         */
        fun encodeSafeMintCalldata(recipientAddress: String, tokenUri: String): String {
            val cleanAddr = recipientAddress.removePrefix("0x").removePrefix("0X").lowercase(Locale.US).padStart(64, '0')
            val stringOffsetHex = BigInteger.valueOf(64L).toString(16).padStart(64, '0')
            val uriBytes = tokenUri.toByteArray(Charsets.UTF_8)
            val lengthHex = BigInteger.valueOf(uriBytes.size.toLong()).toString(16).padStart(64, '0')
            val rawUriHex = uriBytes.joinToString("") { "%02x".format(it) }
            val padLen = ((rawUriHex.length + 63) / 64) * 64
            val paddedUriHex = rawUriHex.padEnd(maxOf(64, padLen), '0')
            return "0xd204c45e$cleanAddr$stringOffsetHex$lengthHex$paddedUriHex"
        }

        /**
         * ABI-encodes ERC-1155 mint(address to, uint256 id, uint256 amount, bytes data) -> selector 0x731133e9
         */
        fun encodeErc1155MintCalldata(recipientAddress: String, tokenId: Long, amount: Long): String {
            val cleanAddr = recipientAddress.removePrefix("0x").removePrefix("0X").lowercase(Locale.US).padStart(64, '0')
            val idHex = BigInteger.valueOf(tokenId.coerceAtLeast(1L)).toString(16).padStart(64, '0')
            val amountHex = BigInteger.valueOf(amount.coerceAtLeast(1L)).toString(16).padStart(64, '0')
            val dataOffsetHex = BigInteger.valueOf(128L).toString(16).padStart(64, '0')
            val emptyBytesLenHex = "0".repeat(64)
            return "0x731133e9$cleanAddr$idHex$amountHex$dataOffsetHex$emptyBytesLenHex"
        }

        /**
         * ABI-encodes ERC-721 safeTransferFrom(address from, address to, uint256 tokenId) -> selector 0x42842e0e
         */
        fun encodeErc721TransferCalldata(fromAddress: String, toAddress: String, tokenId: Long): String {
            val cleanFrom = fromAddress.removePrefix("0x").removePrefix("0X").lowercase(Locale.US).padStart(64, '0')
            val cleanTo = toAddress.removePrefix("0x").removePrefix("0X").lowercase(Locale.US).padStart(64, '0')
            val idHex = BigInteger.valueOf(tokenId.coerceAtLeast(0L)).toString(16).padStart(64, '0')
            return "0x42842e0e$cleanFrom$cleanTo$idHex"
        }

        /**
         * ABI-encodes ERC-1155 safeTransferFrom(address from, address to, uint256 id, uint256 amount, bytes data) -> selector 0xf242432a
         */
        fun encodeErc1155TransferCalldata(fromAddress: String, toAddress: String, tokenId: Long, amount: Long): String {
            val cleanFrom = fromAddress.removePrefix("0x").removePrefix("0X").lowercase(Locale.US).padStart(64, '0')
            val cleanTo = toAddress.removePrefix("0x").removePrefix("0X").lowercase(Locale.US).padStart(64, '0')
            val idHex = BigInteger.valueOf(tokenId.coerceAtLeast(1L)).toString(16).padStart(64, '0')
            val amountHex = BigInteger.valueOf(amount.coerceAtLeast(1L)).toString(16).padStart(64, '0')
            val dataOffsetHex = BigInteger.valueOf(160L).toString(16).padStart(64, '0')
            val emptyBytesLenHex = "0".repeat(64)
            return "0xf242432a$cleanFrom$cleanTo$idHex$amountHex$dataOffsetHex$emptyBytesLenHex"
        }
    }
}
