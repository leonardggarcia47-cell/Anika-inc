package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.nexus.AgentCodeWorkflowGenerator
import com.example.nexus.MusicAssetRegistryEngine
import com.example.nexus.NftAgentSuiteEngine
import com.example.nexus.NftAgentSuiteUiState
import com.example.nexus.NftCommandCenterService
import com.example.nexus.NftStudioAiClient
import com.example.nexus.NftSuiteTab
import com.example.ui.screens.NftAgentSuiteScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.EthPriceQuote
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.TokenCollateralCheckResult
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NftAgentSuiteRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var engine: NftAgentSuiteEngine
    private lateinit var commandCenter: NftCommandCenterService
    private lateinit var musicRegistry: MusicAssetRegistryEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val testAiClient = object : NftStudioAiClient {
            override suspend fun generateArtworkBitmap(prompt: String): Result<Pair<Bitmap, String>> {
                val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
                return Result.success(bmp to "gemini-nano-banana-2.1")
            }

            override suspend fun generateStructuredMetadataJson(
                name: String,
                collectionName: String,
                conceptPrompt: String,
                creatorAttribution: String,
                ownerAttribution: String,
            ): Result<Pair<JSONObject, String>> {
                val obj = JSONObject().apply {
                    put("name", name)
                    put("description", "Verified ERC-721 studio draft for $collectionName.")
                    put(
                        "attributes",
                        JSONArray()
                            .put(JSONObject().put("trait_type", "Network").put("value", "Base 8453"))
                            .put(JSONObject().put("trait_type", "Provenance").put("value", "ANIKA Studio")),
                    )
                    put("rarity_tier", "Genesis Vault")
                }
                return Result.success(obj to "gemini-4-hydrogen")
            }
        }
        val fakeBaseRpcClient = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(address: String, customRpcUrl: String?): Result<BaseAddressRpcTelemetry> {
                return Result.success(
                    BaseAddressRpcTelemetry(
                        address = address,
                        ethBalanceFormatted = "1.25 ETH",
                        ethBalanceDecimal = BigDecimal("1.25"),
                        txCount = 42,
                        eip7702DelegatedTo = null,
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
            }

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> {
                return Result.success(
                    EthPriceQuote(
                        priceUsd = 3200.0,
                        roundId = "1",
                        updatedAtEpochSec = 1_700_000_000L,
                        sourceLabel = "Test Feed",
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
            }

            override suspend fun verifyTransaction(txHash: String, customRpcUrl: String?): Result<BaseTxVerificationResult> {
                return Result.success(
                    BaseTxVerificationResult(
                        txHash = txHash,
                        isIndexed = true,
                        statusLabel = "CONFIRMED",
                        blockNumber = 24_123_456L,
                        fromAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                        toAddress = "0x1111111111111111111111111111111111118453",
                        valueEthFormatted = "0.002 ETH",
                        gasUsed = 65_000L,
                        baseScanUrl = "https://basescan.org/tx/$txHash",
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
            }

            override suspend fun verifyTokenCollateral(
                contractAddress: String,
                ownerAddress: String,
                tokenId: String,
                standard: String,
                customRpcUrl: String?,
            ): Result<TokenCollateralCheckResult> {
                return Result.success(
                    TokenCollateralCheckResult(
                        contractAddress = contractAddress,
                        ownerAddress = ownerAddress,
                        standard = standard,
                        tokenId = tokenId,
                        balanceRaw = "1",
                        isVerifiedHolder = true,
                        ownerOfTokenAddress = ownerAddress,
                        contractHasBytecode = true,
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
            }
        }
        val fakeCodeGenerator = object : AgentCodeWorkflowGenerator {
            override suspend fun generateWorkflowArtifact(
                assignedAgent: String,
                targetRepo: String,
                workflowType: String,
                objective: String,
            ): Result<Pair<String, String>> {
                return Result.success("// Generated for $targetRepo ($workflowType)\ncontract AnikaNftBridge {}" to "gemini-4-hydrogen")
            }
        }

        engine = NftAgentSuiteEngine(
            dao = db.nftAgentDao(),
            aiClient = testAiClient,
        )
        commandCenter = NftCommandCenterService(
            dao = db.nftAgentDao(),
            baseRpcClient = fakeBaseRpcClient,
            codeGenerator = fakeCodeGenerator,
        )
        musicRegistry = MusicAssetRegistryEngine(db.musicAssetDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun roomV22AndV23_seedsHonestDraftStateCommandCenterAndAllModules() {
        runBlocking {
            engine.ensureSeeded()
            commandCenter.ensureSeeded()

            val collections = db.nftAgentDao().getCollectionsOnce()
            val drafts = db.nftAgentDao().getDraftAssetsOnce()
            val policies = db.nftAgentDao().getGitHubRepoPoliciesOnce()
            val marketplaces = db.nftAgentDao().getMarketplaceConnectorsOnce()
            val builders = db.nftAgentDao().getBuilderConnectorsOnce()
            val audits = db.nftAgentDao().getAuditOperationsOnce()
            val delegations = db.nftAgentDao().getServiceDelegationsOnce()
            val listings = db.nftAgentDao().getMarketplaceListingsOnce()
            val workflows = db.nftAgentDao().getAgentRepoWorkflowsOnce()

            assertEquals(1, collections.size)
            assertNull(collections.first().contractAddress)
            assertEquals("DRAFT", collections.first().status)
            assertEquals(8453L, collections.first().chainId)

            assertEquals(1, drafts.size)
            assertEquals("DRAFT", drafts.first().mintStatus)
            assertEquals("NOT_PUBLISHED", drafts.first().marketplacePublishStatus)
            assertEquals("", drafts.first().imageLocalPath)

            assertEquals(1, policies.size)
            assertEquals("GITHUB_APP_INSTALLATION", policies.first().authMode)
            assertTrue(policies.first().isAllowlisted)

            assertEquals(3, marketplaces.size)
            assertTrue(marketplaces.any { it.providerKey == "OPENSEA" })
            assertTrue(marketplaces.any { it.providerKey == "MAGIC_EDEN" })
            assertTrue(marketplaces.any { it.providerKey == "RARIBLE" && it.adapterStatus == "ADAPTER_INTERFACE_ONLY" })

            assertEquals(9, builders.size)
            assertEquals(4, delegations.size)
            assertEquals(1, listings.size)
            assertEquals(1, workflows.size)
            assertTrue(audits.any { it.operationType == "STUDIO_INITIALIZED" })
        }
    }

    @Test
    fun githubAppAgent_enforcesAllowlistAndNeverFabricatesRemotePrWithoutToken() {
        runBlocking {
            engine.ensureSeeded()

            val deniedResult = engine.prepareOrExecuteGitHubPr(
                draftId = NftAgentSuiteEngine.DEFAULT_DRAFT_ID,
                owner = "unauthorized-org",
                repo = "random-repo",
                installationTokenOptional = null,
            )
            assertTrue(deniedResult.isFailure)
            assertTrue(deniedResult.exceptionOrNull() is SecurityException)

            val blockedOutcome = engine.prepareOrExecuteGitHubPr(
                draftId = NftAgentSuiteEngine.DEFAULT_DRAFT_ID,
                owner = "leonardggarcia47-cell",
                repo = "Anika-inc",
                installationTokenOptional = null,
            )
            assertTrue(blockedOutcome.isSuccess)
            val outcome = blockedOutcome.getOrThrow()
            assertEquals("BLOCKED_MISSING_CREDENTIALS", outcome.status)
            assertEquals("LOCAL_STAGED_ONLY", outcome.prUrlOrReference)

            val draft = db.nftAgentDao().getDraftAssetsOnce().first()
            assertEquals("NOT_PUBLISHED", draft.marketplacePublishStatus)
        }
    }

    @Test
    fun raribleConnector_exposesTypedInterfaceStubStatus() {
        runBlocking {
            engine.ensureSeeded()
            val res = engine.runMarketplaceDiscovery("RARIBLE", "anika-collection", null)
            assertTrue(res.isSuccess)
            val connector = res.getOrThrow()
            assertEquals("ADAPTER_INTERFACE_ONLY", connector.adapterStatus)
            assertTrue(connector.lastDiscoverySummary.contains("docs.rarible.org"))
        }
    }

    @Test
    fun selfCustodyMintBuilder_preparesUnsignedBaseTxWithoutPrivateKeysOrFakeMint() {
        runBlocking {
            engine.ensureSeeded()
            val contract = "0x1111111111111111111111111111111111118453"
            val recipient = LeonardGarciaRegistry.VALIDATOR_ADDRESS
            val res = engine.prepareMintTransaction(
                draftId = NftAgentSuiteEngine.DEFAULT_DRAFT_ID,
                contractAddress = contract,
                recipientAddress = recipient,
                mintPriceEth = "0.002",
                chainId = 8453L,
            )
            assertTrue(res.isSuccess)
            val prepared = res.getOrThrow()
            assertEquals("TX_PREPARED", prepared.mintStatus)
            assertEquals(contract, prepared.preparedTxTo)
            assertEquals("0x71afd498d0000", prepared.preparedTxValueWeiHex)
            assertNotNull(prepared.preparedTxDataHex)
            assertTrue(prepared.preparedTxDataHex!!.startsWith("0xd204c45e"))
            assertNull(prepared.signedTxHash)
        }
    }

    @Test
    fun aiStudio_persistsRenderedArtworkPngAndStructuredMetadata() {
        runBlocking {
            engine.ensureSeeded()

            val artRes = engine.generateArtworkForDraft(
                context = context,
                draftId = NftAgentSuiteEngine.DEFAULT_DRAFT_ID,
                promptOverride = "Obsidian emerald autonomous geometric totem",
            )
            assertTrue(artRes.isSuccess)
            val withArt = artRes.getOrThrow()
            assertTrue(File(withArt.imageLocalPath).exists())
            assertEquals("gemini-nano-banana-2.1", withArt.imageModelUsed)

            val metaRes = engine.generateMetadataForDraft(
                draftId = NftAgentSuiteEngine.DEFAULT_DRAFT_ID,
                conceptOverride = "Obsidian emerald autonomous geometric totem",
            )
            assertTrue(metaRes.isSuccess)
            val withMeta = metaRes.getOrThrow()
            assertEquals("METADATA_GENERATED", withMeta.mintStatus)
            assertTrue(withMeta.tokenMetadataJson.contains("ERC-721"))
            assertTrue(withMeta.attributesJson.contains("Genesis Vault"))
        }
    }

    @Test
    fun serviceDelegationBoundary_protectsWalletCustodyAndGovernsAgentDrafting() {
        runBlocking {
            engine.ensureSeeded()
            commandCenter.ensureSeeded()

            val custodyToggle = commandCenter.toggleServiceDelegation("svc-wallet-custody")
            assertTrue(custodyToggle.isFailure)
            assertTrue(custodyToggle.exceptionOrNull() is SecurityException)

            val pauseAiStudio = commandCenter.toggleServiceDelegation("svc-ai-studio")
            assertTrue(pauseAiStudio.isSuccess)
            assertEquals(false, pauseAiStudio.getOrThrow().isDelegationActive)

            val blockedDraft = commandCenter.createTypedDraftAsset(
                collectionId = NftAgentSuiteEngine.DEFAULT_COLLECTION_ID,
                name = "Blocked Video Draft",
                mediaType = "VIDEO_NFT",
                tokenStandard = "ERC-1155",
                tokenIdOrSupply = "50",
                artPrompt = "Video prompt",
                creatorAttribution = "ANIKA",
                ownerAttribution = "Leonard Garcia",
            )
            assertTrue(blockedDraft.isFailure)
            assertTrue(blockedDraft.exceptionOrNull() is SecurityException)

            val resumeAiStudio = commandCenter.toggleServiceDelegation("svc-ai-studio")
            assertTrue(resumeAiStudio.isSuccess)
            val createdDraft = commandCenter.createTypedDraftAsset(
                collectionId = NftAgentSuiteEngine.DEFAULT_COLLECTION_ID,
                name = "Sovereign Video Drop",
                mediaType = "VIDEO_NFT",
                tokenStandard = "ERC-1155",
                tokenIdOrSupply = "50",
                artPrompt = "Anamorphic emerald wave loop",
                creatorAttribution = "ANIKA",
                ownerAttribution = "Leonard Garcia",
            )
            assertTrue(createdDraft.isSuccess)
            val draft = createdDraft.getOrThrow()
            assertEquals("VIDEO_NFT", draft.assetMediaType)
            assertEquals("ERC-1155", draft.tokenStandard)
            assertEquals("50", draft.tokenIdOrSupply)
        }
    }

    @Test
    fun musicNftDivision_convertsRegistryTrackIntoErc1155AndStagesListings() {
        runBlocking {
            engine.ensureSeeded()
            commandCenter.ensureSeeded()
            musicRegistry.ensureSeeded()

            val track = db.musicAssetDao().getMusicAssetsOnce().first { it.id == MusicAssetRegistryEngine.INTEGRATED_ASSET_ID }
            val royalties = db.musicAssetDao().getRoyaltiesForAssetOnce(track.id)

            val convertedRes = commandCenter.convertMusicAssetToNftDraft(
                musicAsset = track,
                collectionId = NftAgentSuiteEngine.DEFAULT_COLLECTION_ID,
                tokenStandard = "ERC-1155",
                supplyCount = "250",
                royalties = royalties,
            )
            assertTrue(convertedRes.isSuccess)
            val musicDraft = convertedRes.getOrThrow()
            assertEquals("MUSIC_NFT", musicDraft.assetMediaType)
            assertEquals("ERC-1155", musicDraft.tokenStandard)
            assertEquals("250", musicDraft.tokenIdOrSupply)
            assertEquals(track.id, musicDraft.sourceMusicAssetId)
            assertTrue(musicDraft.tokenMetadataJson.contains(track.artistCredits))

            val mintPrepared = engine.prepareMintTransaction(
                draftId = musicDraft.id,
                contractAddress = "0x2222222222222222222222222222222222228453",
                recipientAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                mintPriceEth = "0",
                chainId = 8453L,
            ).getOrThrow()
            assertTrue(mintPrepared.preparedTxDataHex!!.startsWith("0x731133e9"))

            val staged = commandCenter.stageMultiMarketplaceListings(
                draftId = musicDraft.id,
                marketplaceKeys = listOf("OPENSEA", "MAGIC_EDEN", "RARIBLE"),
                listPriceEth = "0.08",
                royaltyBps = 750,
            ).getOrThrow()
            assertEquals(3, staged.size)
            assertEquals("STAGED_DRAFT", staged.first { it.marketplaceKey == "OPENSEA" }.listingStatus)
            assertEquals("CREDENTIALS_REQUIRED", staged.first { it.marketplaceKey == "RARIBLE" }.listingStatus)
        }
    }

    @Test
    fun aiGitHubWorkflowAndWalletTransfersVerifyOnBaseMainnet() {
        runBlocking {
            engine.ensureSeeded()
            commandCenter.ensureSeeded()

            val deniedWf = commandCenter.runAgentGitHubWorkflow(
                assignedAgent = "Meta Muse",
                owner = "evil-org",
                repo = "untrusted",
                workflowType = "INTEGRATION_CODE_GEN",
                objective = "Write code",
            )
            assertTrue(deniedWf.isFailure)
            assertTrue(deniedWf.exceptionOrNull() is SecurityException)

            val allowedWf = commandCenter.runAgentGitHubWorkflow(
                assignedAgent = "Meta Muse GitHub Agent",
                owner = "leonardggarcia47-cell",
                repo = "Anika-inc",
                workflowType = "INTEGRATION_CODE_GEN",
                objective = "Deploy ERC-721 contract bridge",
            ).getOrThrow()
            assertEquals("CODE_GENERATED_STAGED", allowedWf.executionStatus)
            assertEquals("gemini-4-hydrogen", allowedWf.modelUsed)
            assertTrue(allowedWf.generatedCodeOrPlan.contains("AnikaNftBridge"))

            val transferErc721 = commandCenter.prepareNftTransferTransaction(
                draftId = NftAgentSuiteEngine.DEFAULT_DRAFT_ID,
                contractAddress = "0x1111111111111111111111111111111111118453",
                fromAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                toAddress = "0x3333333333333333333333333333333333338453",
                tokenId = 1L,
                standard = "ERC-721",
            ).getOrThrow()
            assertEquals("TRANSFER_TX_PREPARED", transferErc721.mintStatus)
            assertTrue(transferErc721.preparedTxDataHex!!.startsWith("0x42842e0e"))

            val transferErc1155 = commandCenter.prepareNftTransferTransaction(
                draftId = NftAgentSuiteEngine.DEFAULT_DRAFT_ID,
                contractAddress = "0x1111111111111111111111111111111111118453",
                fromAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                toAddress = "0x3333333333333333333333333333333333338453",
                tokenId = 1L,
                standard = "ERC-1155",
                amount = 10L,
            ).getOrThrow()
            assertTrue(transferErc1155.preparedTxDataHex!!.startsWith("0xf242432a"))

            val fakeHash = "0x" + "ab".repeat(32)
            val txRes = commandCenter.verifyTransactionOnBase(
                txHash = fakeHash,
                draftIdOptional = NftAgentSuiteEngine.DEFAULT_DRAFT_ID,
            ).getOrThrow()
            assertEquals("CONFIRMED", txRes.statusLabel)

            val updatedDraft = db.nftAgentDao().getDraftAssetsOnce().first { it.id == NftAgentSuiteEngine.DEFAULT_DRAFT_ID }
            assertEquals("CONFIRMED", updatedDraft.onchainVerificationStatus)

            val inventory = commandCenter.fetchWalletInventory(
                ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                contractAddressOptional = "0x1111111111111111111111111111111111118453",
                tokenId = "1",
                standard = "ERC721",
            ).getOrThrow()
            assertEquals("1.25 ETH", inventory.telemetry.ethBalanceFormatted)
            assertTrue(inventory.holdingCheck?.isVerifiedHolder == true)
        }
    }

    @Test
    fun nftAgentSuiteScreen_rendersStudioCustodyMusicDivisionAndDelegations() {
        runBlocking {
            engine.ensureSeeded()
            commandCenter.ensureSeeded()
            musicRegistry.ensureSeeded()
            val initialState = NftAgentSuiteUiState(
                activeTab = NftSuiteTab.WALLET_MINT,
                collections = db.nftAgentDao().getCollectionsOnce(),
                draftAssets = db.nftAgentDao().getDraftAssetsOnce(),
                selectedCollectionId = NftAgentSuiteEngine.DEFAULT_COLLECTION_ID,
                selectedDraftId = NftAgentSuiteEngine.DEFAULT_DRAFT_ID,
                gitHubRepoPolicies = db.nftAgentDao().getGitHubRepoPoliciesOnce(),
                marketplaceConnectors = db.nftAgentDao().getMarketplaceConnectorsOnce(),
                builderConnectors = db.nftAgentDao().getBuilderConnectorsOnce(),
                auditOperations = db.nftAgentDao().getAuditOperationsOnce(),
                serviceDelegations = db.nftAgentDao().getServiceDelegationsOnce(),
                marketplaceListings = db.nftAgentDao().getMarketplaceListingsOnce(),
                agentRepoWorkflows = db.nftAgentDao().getAgentRepoWorkflowsOnce(),
                musicRegistryAssets = db.musicAssetDao().getMusicAssetsOnce(),
                musicRoyalties = db.musicAssetDao().getRoyaltiesForAssetOnce(MusicAssetRegistryEngine.INTEGRATED_ASSET_ID),
            )
            var currentTab by androidx.compose.runtime.mutableStateOf(NftSuiteTab.WALLET_MINT)

            composeRule.setContent {
                AnikaTheme(darkTheme = true) {
                    NftAgentSuiteScreen(
                        state = initialState.copy(activeTab = currentTab),
                        linkedWalletAddress = null,
                        isCoinbaseWalletInstalled = false,
                        onSelectTab = { currentTab = it },
                        onSelectCollection = {},
                        onSelectDraft = {},
                        onCreateCollection = { _, _, _, _, _, _, _ -> },
                        onCreateDraft = { _, _, _, _, _ -> },
                        onGenerateArtwork = { _, _ -> },
                        onGenerateMetadata = { _, _ -> },
                        onAddGitHubPolicy = { _, _, _, _ -> },
                        onToggleGitHubAllowlist = {},
                        onDispatchGitHubPr = { _, _, _, _ -> },
                        onRunMarketplaceDiscovery = { _, _, _ -> },
                        onToggleBuilderConnector = {},
                        onPrepareMintTransaction = { _, _, _, _, _ -> },
                        onSendMintViaCoinbaseWallet = {},
                        onConnectWallet = {},
                        onCopyText = { _, _ -> },
                        onOpenUrl = {},
                        onDismissMessages = {},
                    )
                }
            }

            composeRule.waitForIdle()
            composeRule.onNodeWithTag("nft_agent_suite_screen").assertIsDisplayed()
            composeRule.onNodeWithText("ANIKA NFT & Digital Asset Command Center").assertIsDisplayed()
            composeRule.onNodeWithTag("nft_suite_lazy_list")
                .performScrollToNode(hasText("Exchange vs Self-Custody Separation"))
            composeRule.onNodeWithText("Exchange vs Self-Custody Separation").assertIsDisplayed()
            composeRule.onNodeWithTag("nft_suite_lazy_list")
                .performScrollToNode(hasText("Build Unsigned Mint Calldata"))
            composeRule.onNodeWithTag("nft_prepare_mint_tx_btn").assertIsDisplayed()

            composeRule.onNodeWithTag("nft_suite_lazy_list")
                .performScrollToNode(hasText("Music NFTs"))
            composeRule.onNodeWithTag("nft_tab_music_division").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("nft_suite_lazy_list")
                .performScrollToNode(hasText("Music NFT Division (Integrated Registry)"))
            composeRule.onNodeWithTag("music_nft_division_panel").assertIsDisplayed()

            composeRule.onNodeWithTag("nft_suite_lazy_list")
                .performScrollToNode(hasText("Connectors & Auth"))
            composeRule.onNodeWithTag("nft_tab_operations").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("nft_suite_lazy_list")
                .performScrollToNode(hasText("Delegated Service Accounts & Authorization Boundaries"))
            composeRule.onNodeWithTag("service_delegations_card").assertIsDisplayed()
        }
    }
}
