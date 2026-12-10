package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.AiDevCenterSection
import com.example.data.model.MasterIpAssetRecordEntity
import com.example.data.model.MusicAssetEntity
import com.example.data.model.VerifiedAssetRecord
import com.example.nexus.AiDesignedDeveloperTool
import com.example.nexus.AiDevAiClient
import com.example.nexus.AiDevCenterUiState
import com.example.nexus.AiDeveloperEngineeringEngine
import com.example.nexus.AiGeneratedCodeArtifact
import com.example.nexus.AiGeneratedContractSpec
import com.example.nexus.BaseAssetBroadcastEngine
import com.example.nexus.ContractFactoryCategory
import com.example.nexus.SmartContractFactoryAndLab
import com.example.ui.screens.AiDeveloperCenterScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.EthPriceQuote
import com.example.wallet.LeonardGarciaRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiDeveloperPlatformRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var fakeRpc: BaseRpcClient
    private lateinit var fakeAi: AiDevAiClient
    private lateinit var devEngine: AiDeveloperEngineeringEngine
    private lateinit var contractLab: SmartContractFactoryAndLab
    private lateinit var broadcastEngine: BaseAssetBroadcastEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        fakeRpc = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(address: String, customRpcUrl: String?): Result<BaseAddressRpcTelemetry> =
                Result.success(
                    BaseAddressRpcTelemetry(
                        address = address,
                        ethBalanceFormatted = "2.40 ETH",
                        ethBalanceDecimal = BigDecimal("2.40"),
                        txCount = 19,
                        eip7702DelegatedTo = null,
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> =
                Result.success(EthPriceQuote(1690.29, "101", 1764000000L, "Chainlink", "https://mainnet.base.org"))

            override suspend fun verifyTransaction(txHash: String, customRpcUrl: String?): Result<BaseTxVerificationResult> =
                Result.success(
                    BaseTxVerificationResult(
                        txHash = txHash,
                        isIndexed = true,
                        statusLabel = "CONFIRMED",
                        blockNumber = 62297488L,
                        fromAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                        toAddress = LeonardGarciaRegistry.allContracts.first { it.id == "anika_nft" }.address,
                        valueEthFormatted = "0.0",
                        gasUsed = 98_420L,
                        baseScanUrl = "https://basescan.org/tx/$txHash",
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
        }

        fakeAi = object : AiDevAiClient {
            override suspend fun generateCodeArtifact(
                kind: String,
                specification: String,
                existingContextSummary: String,
            ): Result<AiGeneratedCodeArtifact> = Result.success(
                AiGeneratedCodeArtifact(
                    relativePath = "sandbox/GeneratedHelper.kt",
                    language = "KOTLIN",
                    moduleCategory = "SANDBOX_KOTLIN",
                    codeContent = "package com.example.sandbox\nobject GeneratedHelper { fun ok() = true }",
                    architectureNotes = "Clean sandbox artifact",
                    modelUsed = "gemini-4-hydrogen",
                ),
            )

            override suspend fun generateSmartContractSpec(
                contractType: String,
                contractName: String,
                objective: String,
                existingContractsSummary: String,
            ): Result<AiGeneratedContractSpec> = Result.success(
                AiGeneratedContractSpec(
                    contractName = contractName,
                    symbolOrTag = "ANIKAIP",
                    soliditySource = "// SPDX-License-Identifier: MIT\npragma solidity ^0.8.24;\ncontract $contractName { address public owner = ${LeonardGarciaRegistry.VALIDATOR_ADDRESS}; event Registered(bytes32 d); function ping(bytes32 d) external { require(msg.sender == owner); emit Registered(d); } }",
                    interfaceSource = "interface I$contractName { function ping(bytes32 d) external; }",
                    deployScriptSource = "forge create $contractName --chain base",
                    upgradePlanSource = "Immutable owner gate + Safe migration.",
                    testSuiteSource = "contract ${contractName}Test { function testPing() public {} function testFuzzPing() public {} }",
                    securityNotes = "CEI verified; zero delegatecall.",
                    modelUsed = "gemini-4-hydrogen",
                ),
            )

            override suspend fun designCustomDeveloperTool(
                objective: String,
                existingToolIdsCsv: String,
            ): Result<AiDesignedDeveloperTool> = Result.success(
                AiDesignedDeveloperTool(
                    toolId = "ai_custom_metadata_verifier",
                    displayName = "Metadata URI Checksum Verifier",
                    description = objective,
                    interfaceSignature = "suspend fun verify(input: String): Result<String>",
                    implementationSource = "object MetadataVerifier { fun run(s: String) = s.trim() }",
                    inputSchemaJson = "{\"type\":\"object\"}",
                    outputSchemaJson = "{\"type\":\"object\"}",
                    permissionTier = "SANDBOX_AUTONOMOUS",
                    modelUsed = "gemini-4-hydrogen",
                ),
            )
        }

        devEngine = AiDeveloperEngineeringEngine(
            dao = db.aiDevPlatformDao(),
            universalConnectDao = db.universalConnectDao(),
            garciaExchangeDao = db.garciaExchangeDao(),
            baseRpcClient = fakeRpc,
            aiClient = fakeAi,
        )
        contractLab = SmartContractFactoryAndLab(
            dao = db.aiDevPlatformDao(),
            nexusToolboxDao = db.nexusToolboxDao(),
            onchainDeploymentDao = db.onchainDeploymentDao(),
            ledgerAuditDao = db.ledgerAuditDao(),
            baseRpcClient = fakeRpc,
            aiClient = fakeAi,
        )
        broadcastEngine = BaseAssetBroadcastEngine(
            dao = db.aiDevPlatformDao(),
            verifiedAssetDao = db.verifiedAssetDao(),
            masterIpCatalogDao = db.masterIpCatalogDao(),
            musicAssetDao = db.musicAssetDao(),
            ledgerAuditDao = db.ledgerAuditDao(),
            onchainDeploymentDao = db.onchainDeploymentDao(),
            baseRpcClient = fakeRpc,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seedsAll31BuiltinToolsAnd7Agents_andExecutesEveryToolAndRollback() = runBlocking {
        devEngine.ensureSeeded()
        val tools = devEngine.devToolsFlow.first()
        val agents = devEngine.agentProfilesFlow.first()

        assertEquals(31, tools.size)
        assertEquals(13, tools.count { it.category == "CODE" })
        assertEquals(10, tools.count { it.category == "BUILD" })
        assertEquals(8, tools.count { it.category == "REPO" })
        assertEquals(7, agents.size)
        assertEquals(AiDeveloperEngineeringEngine.SEVEN_NAMED_AGENTS.toSet(), agents.map { it.agentName }.toSet())

        // Execute all 31 built-in tools in sequence (rollback runs last to restore edited file)
        for (toolId in AiDeveloperEngineeringEngine.ALL_31_BUILTIN_TOOL_IDS) {
            val res = devEngine.executeDevTool(toolId, inputArg = "AnikaProvenanceHelper")
            assertTrue("Tool $toolId failed: ${res.exceptionOrNull()}", res.isSuccess)
        }

        val updatedTools = db.aiDevPlatformDao().getDevToolsOnce()
        assertTrue(updatedTools.all { it.executionCount >= 1 })

        val repoCommits = db.aiDevPlatformDao().getRepoHistoryOnce()
        assertTrue(repoCommits.any { it.actionType == "ROLLBACK" && it.isRolledBack })
        assertTrue(repoCommits.any { it.actionType == "PR_DRAFT" && it.remoteRepoStatus == "GITHUB_REMOTE_UNCONFIGURED" })

        val buildReports = db.aiDevPlatformDao().getBuildReportsOnce()
        assertEquals(9, buildReports.size) // 9 build/analysis reports logged cleanly (ai_fix_build_errors edits workspace)
    }

    @Test
    fun toolFactory_preventsDuplicates_auditsViaSentinel_andRegistersCustomTool() = runBlocking {
        devEngine.ensureSeeded()

        // Must block duplicating a built-in tool name/id
        val dupBuiltIn = devEngine.buildAndRegisterDeveloperTool("ai_read_project_source", useAi = false)
        assertTrue(dupBuiltIn.isFailure)

        // Register a clean custom tool
        val created = devEngine.buildAndRegisterDeveloperTool("Validate Base ERC-721 metadata", useAi = true).getOrThrow()
        assertEquals("ai_custom_metadata_verifier", created.toolId)
        assertEquals("APPROVED_BY_SENTINEL", created.securityReviewStatus)
        assertEquals("PASSED", created.unitTestStatus)
        assertTrue(created.isCustomCreated)

        // Must block re-registering duplicate custom tool
        val dupCustom = devEngine.buildAndRegisterDeveloperTool("Metadata URI Checksum Verifier", useAi = false)
        assertTrue(dupCustom.isFailure)

        // Execute custom tool & verify metrics update
        val exec = devEngine.executeDevTool(created.toolId, "ipfs://test")
        assertTrue(exec.isSuccess)
        assertEquals(1, db.aiDevPlatformDao().getDevToolById(created.toolId)!!.executionCount)
    }

    @Test
    fun smartContractFactory_inspectsExistingFirst_runs11GateLab_andReconcilesBaseDeploy() = runBlocking {
        devEngine.ensureSeeded()

        val inspection = contractLab.inspectExistingBaseContracts()
        assertTrue(inspection.staticRegistryCount >= 4)
        assertTrue(inspection.existingContractsSummary.any { it.contains("Anika", ignoreCase = true) })

        val artifact = contractLab.generateContractBundle(
            category = ContractFactoryCategory.ERC721,
            contractNameInput = "AnikaMusicDeed721",
            symbolInput = "AMDEED",
            objective = "ERC-721 IP Registry on Base 8453 preserving unlocked status.",
            ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            useAiEnhancement = true,
        ).getOrThrow()

        assertTrue(artifact.soliditySource.contains("contract AnikaMusicDeed721"))
        assertTrue(artifact.predictedAddress.startsWith("0x"))

        val (testedContract, gates) = contractLab.runElevenGateTestingLab(artifact.id).getOrThrow()
        assertEquals(11, gates.size)
        assertEquals(11, testedContract.testingLabScore)
        // Honest check: external solc/forge/slither CLIs are absent or reported explicitly without faking
        assertTrue(gates.any { it.gateNumber == 1 && (it.status == "ENV_CLI_MISSING_INTERNAL_PASS" || it.status == "PASS") })
        assertTrue(gates.any { it.gateNumber == 10 && it.status == "PASS" })

        val txHash = "0x" + "cd".repeat(32)
        val submitted = contractLab.recordDeploymentSignatureResult(artifact.id, txHash, null).getOrThrow()
        assertEquals("SUBMITTED", submitted.deploymentStatus)

        val verified = contractLab.verifyDeployedContractReceipt(artifact.id).getOrThrow()
        assertEquals("CONFIRMED", verified.statusLabel)

        val finalContract = db.aiDevPlatformDao().getSmartContractById(artifact.id)!!
        assertEquals("VERIFIED", finalContract.deploymentStatus)
        assertTrue(db.ledgerAuditDao().observeLedgerAuditEntries().first().any { it.txHash == txHash })
    }

    @Test
    fun broadcastEngine_discoversIndividualUnlockedAssets_stagesAndReconcilesOnWalletSign() = runBlocking {
        devEngine.ensureSeeded()

        db.verifiedAssetDao().upsertVerifiedAssets(
            listOf(
                VerifiedAssetRecord(
                    id = "va-1",
                    title = "Leonard Garcia Patent & IP Deed #1",
                    subtitle = "Legal IP Filing",
                    docketOrReceipt = "ANIKA-IP-01",
                    dateLabel = "2026",
                    valuationUsd = 1_250_000L,
                    secondaryValueLabel = "UNLOCKED",
                    anchorOrSigner = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                    referenceHash = "0x1111",
                    statusBadge = "Verified",
                ),
            ),
        )
        db.masterIpCatalogDao().upsertMasterIpAssets(
            listOf(
                MasterIpAssetRecordEntity(
                    id = "mip-1",
                    title = "Anika Space Cartoon Episode 1",
                    category = "VIDEO",
                    subcategory = "Animation Episode",
                    creatorAttribution = "Leonard Garcia",
                    ownerDeclaredValueUsd = 450_000.0,
                    ownerAskingPriceUsd = 500_000.0,
                    accountSource = "ACCOUNT_2_VIDEO_DOCS",
                    sourceAccountEmail = "anika.creative.drive@gmail.com",
                    originalFilename = "episode1_master.mp4",
                    fileFormat = "mp4",
                    durationOrSize = "12m 30s",
                    creationDate = "2026-12-09",
                    descriptionAndFunction = "Individual cartoon episode master.",
                    versionTag = "Finished Master",
                    canonicalClusterId = "cluster-ep1",
                    checksumOrSha256 = "0x2222",
                    evidenceNotes = "Individual video creation",
                    createdAtEpochMs = 1L,
                ),
            ),
        )
        db.musicAssetDao().upsertMusicAsset(
            MusicAssetEntity(
                id = "mus-1",
                trackTitle = "Southern West Coast Heavy 432Hz Master",
                artistCredits = "Leonard Garcia",
                catalogOwner = "Anika Incorporated",
                organization = "Garcia Sounds",
                label = "Anika Music",
                genre = "West Coast",
                releaseType = "Single",
                status = "Mastered",
                bpm = 92,
                musicalKey = "F#m",
                frequencyReferences = "432Hz/528Hz",
                productionElements = "808 + Rhodes",
                productionDirection = "Master Stereo",
                ipClassification = "MASTER_COMPOSITION",
                compositionOwnership = "100% Leonard Garcia",
                masterRecordingOwnership = "100% Anika Inc",
                ownershipChainNote = "Unlocked Master",
                isrcCode = "US-ANIKA-26-00001",
                upcCode = "198000000001",
                publishingIdentifier = "ASCAP-ANIKA-01",
                coverArtUrl = "https://anika.inc/cover.png",
                musicVideoUrl = "https://anika.inc/video.mp4",
                audioMasterUri = "content://anika/audio/master.wav",
                audioFormat = "WAV 24-bit",
                digitalProvenanceSha256 = "0x3333",
                blockchainProvenanceRef = null,
                technologyPositioningSummary = "Base 8453 provenanced master",
                sourceTrackReference = "suno-001",
                integrationSummary = "Unlocked Audio Master",
                createdAtEpochMs = 1L,
                updatedAtEpochMs = 1L,
            ),
        )

        val candidates = broadcastEngine.discoverIndividualIpAssets()
        assertEquals(3, candidates.size)
        assertTrue(candidates.all { it.lockStatusInvariant == "UNLOCKED_AVAILABLE" })

        val (batch, items) = broadcastEngine.stageAndSimulateBroadcastBatch(
            batchTitle = "Anika Full Individual IP Batch",
            selectedSourceIds = candidates.map { it.sourceAssetId }.toSet(),
            ipfsGatewayConfigured = false,
        ).getOrThrow()

        assertEquals(3, batch.assetCount)
        assertEquals("AWAITING_OWNER_WALLET_SIGNATURE", batch.walletApprovalStatus)
        assertTrue(batch.ipfsPinStatus.contains("IPFS_CONFIG_REQUIRED"))
        assertTrue(items.all { it.lockStatusInvariant == "UNLOCKED_AVAILABLE" })

        val txHash = "0x" + "ef".repeat(32)
        val signed = broadcastEngine.recordBroadcastWalletSignature(batch.id, txHash, null).getOrThrow()
        assertEquals("SUBMITTED", signed.walletApprovalStatus)

        val receipt = broadcastEngine.verifyBroadcastReceiptAndReconcile(batch.id).getOrThrow()
        assertEquals("CONFIRMED", receipt.statusLabel)

        val reconciledItems = db.aiDevPlatformDao().getBroadcastItemsForBatchOnce(batch.id)
        assertTrue(reconciledItems.all { it.broadcastStatus == "CONFIRMED_ONCHAIN" && it.lockStatusInvariant == "UNLOCKED_AVAILABLE" })
        assertTrue(db.ledgerAuditDao().observeLedgerAuditEntries().first().any { it.txHash == txHash && it.rail == "BASE_8453_IP_BROADCAST" })
    }

    @Test
    fun twelveStepEngineeringCycle_pausesAtDeployStageUntilOwnerWalletApproval() = runBlocking {
        devEngine.ensureSeeded()
        val task = devEngine.createCycleTask("Cycle Validation", "Run full 12-stage cycle", "ANIKA COMMAND")

        // Advance stages 1 -> 7 (DESIGN..SIMULATE)
        repeat(6) {
            val advanced = devEngine.advanceCycleStage(task.id, grantOwnerWalletApproval = false).getOrThrow()
            assertEquals("STAGE_COMPLETE", advanced.status)
        }
        // Stage 8 (DEPLOY) MUST block without owner approval
        val gatedDeploy = devEngine.advanceCycleStage(task.id, grantOwnerWalletApproval = false).getOrThrow()
        assertEquals("DEPLOY", gatedDeploy.currentCycleStage)
        assertEquals("AWAITING_WALLET_APPROVAL", gatedDeploy.status)

        // Grant wallet approval -> advances through remaining stages 9..12
        val approvedDeploy = devEngine.advanceCycleStage(task.id, grantOwnerWalletApproval = true).getOrThrow()
        assertEquals("VERIFY", approvedDeploy.currentCycleStage)
        repeat(3) {
            devEngine.advanceCycleStage(task.id, grantOwnerWalletApproval = true).getOrThrow()
        }
        val finalTask = db.aiDevPlatformDao().getAgentTaskById(task.id)!!
        assertEquals("IMPROVE", finalTask.currentCycleStage)
        assertEquals("COMPLETED", finalTask.status)
        assertTrue(db.universalConnectDao().observeAuditLedger().first().isNotEmpty())
    }

    @Test
    fun aiDeveloperCenterScreen_navigatesSectionsAndTriggersActions() {
        val (seededTools, seededAgents, seededTasks) = runBlocking {
            devEngine.ensureSeeded()
            Triple(
                devEngine.devToolsFlow.first(),
                devEngine.agentProfilesFlow.first(),
                devEngine.agentTasksFlow.first(),
            )
        }
        var executedToolId = ""
        var discoveredClicked = false
        var uiState by mutableStateOf(
            AiDevCenterUiState(
                activeSection = AiDevCenterSection.AGENT_WORKSPACE,
                devTools = seededTools,
                agentProfiles = seededAgents,
                agentTasks = seededTasks,
                baseBlockNumber = 62297488L,
            ),
        )

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                AiDeveloperCenterScreen(
                    state = uiState,
                    onSelectSection = { uiState = uiState.copy(activeSection = it) },
                    onSelectWorkspaceFile = {},
                    onSelectContract = {},
                    onExecuteTool = { id, _, _ -> executedToolId = id },
                    onGenerateAiCode = { _, _, _ -> },
                    onBuildCustomTool = { _, _ -> },
                    onInspectContracts = {},
                    onGenerateContract = { _, _, _, _, _ -> },
                    onRunElevenGateLab = {},
                    onDeployContractWithWallet = {},
                    onVerifyContractReceipt = {},
                    onDiscoverBroadcastAssets = { discoveredClicked = true },
                    onToggleBroadcastCandidate = {},
                    onStageBroadcastBatch = {},
                    onSignBroadcastWithWallet = {},
                    onVerifyBroadcastReceipt = {},
                    onCreateCycleTask = { _, _, _ -> },
                    onAdvanceCycleStage = { _, _ -> },
                    onRefreshBaseMonitor = {},
                    onConnectWallet = {},
                    onCopyText = { _, _ -> },
                    onDismissMessages = {},
                )
            }
        }

        composeRule.onNodeWithTag("ai_dev_center_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_dev_tab_build_and_repo").performScrollTo().performClick()
        composeRule.onNodeWithTag("tool_filter_CODE").performScrollTo().performClick()
        composeRule.onNodeWithTag("execute_tool_ai_read_project_source").performScrollTo().performClick()
        assertEquals("ai_read_project_source", executedToolId)

        composeRule.onNodeWithTag("ai_dev_center_list").performScrollToIndex(0)
        composeRule.onNodeWithTag("ai_dev_tab_asset_broadcast_engine").performScrollTo().performClick()
        composeRule.onNodeWithTag("discover_ip_assets_btn").performScrollTo().performClick()
        assertTrue(discoveredClicked)
    }
}
