package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.GrowthResearchBlueprint
import com.example.bridge.GrowthResearchClient
import com.example.bridge.GrowthResearchUiState
import com.example.bridge.MetaGraphPublisherClient
import com.example.bridge.MuseAutoPostCodeGenerator
import com.example.bridge.MuseBatchPublishReport
import com.example.bridge.MuseCodeTarget
import com.example.data.local.AnikaDatabase
import com.example.data.model.FacebookConnectionStatus
import com.example.data.model.FacebookPageBuildPackage
import com.example.data.model.SocialFollowerDashboardState
import com.example.data.model.SocialPlatformMetrics
import com.example.data.model.SocialPostingQueueItem
import com.example.data.repository.AnikaRepository
import com.example.ui.AnikaViewModel
import com.example.ui.components.SocialFollowerDashboardSection
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h1200dp")
class MuseGrowthAndAutoposterRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private val viewModelStores = mutableListOf<ViewModelStore>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AnikaRepository(
            dao = database.creatorLinkDao(),
            ledgerDao = database.ledgerAuditDao(),
            verifiedAssetDao = database.verifiedAssetDao(),
            recipeDeedDao = database.recipeDeedDao(),
            ownershipAttestationDao = database.ownershipAttestationDao(),
            ethPriceAlertDao = database.ethPriceAlertDao(),
            agentTradeProposalDao = database.agentTradeProposalDao(),
            rpcNodePingDao = database.rpcNodePingDao(),
            dataRevenueDisclosureDao = database.dataRevenueDisclosureDao(),
            onchainDeploymentDao = database.onchainDeploymentDao(),
        )
        runBlocking { repository.ensureSeeded() }
    }

    @After
    fun tearDown() {
        viewModelStores.forEach { it.clear() }
        viewModelStores.clear()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    private fun createViewModel(
        growthClient: GrowthResearchClient,
        publisherClient: MetaGraphPublisherClient,
    ): AnikaViewModel {
        val store = ViewModelStore()
        viewModelStores.add(store)
        val factory = AnikaViewModel.Factory(
            repository = repository,
            growthResearchClient = growthClient,
            metaGraphPublisherClient = publisherClient,
        )
        return androidx.lifecycle.ViewModelProvider(store, factory)[AnikaViewModel::class.java]
    }

    @Test
    fun museAutoPostCodeGenerator_generatesAllFourTargetsWithLiveQueueAndNoHardcodedSecrets() {
        val pkg = FacebookPageBuildPackage()
        val queue = SocialFollowerDashboardState.defaultQueue()

        val nodeJs = MuseAutoPostCodeGenerator.generateMuseCode(
            target = MuseCodeTarget.META_GRAPH_NODE,
            pkg = pkg,
            queue = queue,
            pageIdHint = "1122334455",
        )
        assertTrue(nodeJs.contains("1122334455"))
        assertTrue(nodeJs.contains("process.env.FB_PAGE_ACCESS_TOKEN"))
        assertTrue(nodeJs.contains("postToFacebook"))
        assertTrue(nodeJs.contains("postToInstagram"))
        assertTrue(nodeJs.contains("sendMessengerUpdate"))

        val python = MuseAutoPostCodeGenerator.generateMuseCode(
            target = MuseCodeTarget.PYTHON_BATCH_RUNNER,
            pkg = pkg,
            queue = queue,
            pageIdHint = "1122334455",
        )
        assertTrue(python.contains("os.environ[\"FB_PAGE_ACCESS_TOKEN\"]"))
        assertTrue(python.contains("anika-muse-queue.json"))

        val yaml = MuseAutoPostCodeGenerator.generateMuseCode(
            target = MuseCodeTarget.CLOUD_RUN_DISPATCHER,
            pkg = pkg,
            queue = queue,
        )
        assertTrue(yaml.contains("anika-muse-autoposter"))
        assertTrue(yaml.contains("messenger_broadcast"))

        val jsonManifest = MuseAutoPostCodeGenerator.buildLiveQueueManifestJson(
            pkg = pkg,
            queue = queue,
            onlyApproved = true,
        )
        assertTrue(jsonManifest.contains("bl w job"))
        assertTrue(jsonManifest.contains("\"messengerBroadcast\""))
        assertFalse(jsonManifest.contains("feazer burn — Strade music poster"))
    }

    @Test
    fun viewModel_2mGrowthResearchStreamsInjectsAndReportsErrorsHonestly() {
        var shouldFail = false
        val fakeGrowth = object : GrowthResearchClient {
            override suspend fun generate2MGrowthBlueprintStream(
                objective: String,
                followersCurrent: Long,
                viewsCurrent: Long,
                platforms: List<SocialPlatformMetrics>,
                queue: List<SocialPostingQueueItem>,
                onPartialJson: (String) -> Unit,
            ): Result<GrowthResearchBlueprint> {
                onPartialJson("{\"headline\":\"2M Meta + Messenger Surge\"")
                if (shouldFail) {
                    return Result.failure(IllegalStateException("App Check attestation unavailable offline"))
                }
                return Result.success(
                    GrowthResearchBlueprint(
                        headline = "2M Meta + Messenger Surge",
                        modelUsed = "gemini-4-hydrogen",
                        executiveThesis = "Pair daily 432 Hz Reel hooks with Messenger keyword ANIKA replies and Facebook creator collabs.",
                        facebookPlaybook = listOf("Crosspost 1 daily public Reel to Page + Music Groups."),
                        instagramReelsPlaybook = listOf("Pin comment 'ANIKA' on @anika_inc_ Reels."),
                        messengerFunnelPlaybook = listOf("Send 432 Hz stem links via m.me/garciaaudit.org."),
                        newFacebookConnectionTactics = listOf("Co-author Collab Reels with PNW Bass Curators"),
                        dailyCadenceTargets = listOf("2 Reels + 5 FB connection DMs daily"),
                        generatedAtUtc = "2026-12-03T12:00:00Z",
                    ),
                )
            }
        }
        val fakePublisher = object : MetaGraphPublisherClient {
            override suspend fun publishPostToFacebookPage(
                pageId: String,
                pageAccessToken: String,
                message: String,
                linkUrl: String?,
            ): Result<String> = Result.success("fb_post_001")
        }

        val vm = createViewModel(fakeGrowth, fakePublisher)

        // Update Facebook, Instagram, and Messenger totals cleanly
        vm.saveMetaChannelTotals(fbViews = 1_500_000L, igViews = 400_000L, messengerViews = 250_000L)
        val afterTotals = vm.socialDashboardState.value
        assertEquals(250_000L, afterTotals.messengerViews)
        assertEquals(2_150_000L, afterTotals.metaCombinedViews)

        // Run Gemini 2M Research -> Success
        vm.run2MGrowthResearchWithGemini("Hit 2M followers and 2M views")
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.socialDashboardState.value.growthResearchState is GrowthResearchUiState.Success
        }
        val successState = vm.socialDashboardState.value.growthResearchState as GrowthResearchUiState.Success
        assertEquals("2M Meta + Messenger Surge", successState.blueprint.headline)

        // Inject plan into queue & Facebook connections
        vm.inject2MGrowthPlanToQueue(successState.blueprint)
        val afterInject = vm.socialDashboardState.value
        assertTrue(afterInject.queueItems.any { it.title.contains("2M Meta + Messenger Surge") && it.postTo.contains("Messenger") })
        assertTrue(afterInject.facebookConnections.any { it.name.contains("PNW Bass Curators") })

        // Verify honest error reporting
        shouldFail = true
        vm.run2MGrowthResearchWithGemini("Retry failure path")
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.socialDashboardState.value.growthResearchState is GrowthResearchUiState.Error
        }
        val errorState = vm.socialDashboardState.value.growthResearchState as GrowthResearchUiState.Error
        assertTrue(errorState.message.contains("App Check"))
    }

    @Test
    fun viewModel_facebookConnectionsAndMuseAutoPosterWorkEndToEnd() {
        val fakeGrowth = object : GrowthResearchClient {
            override suspend fun generate2MGrowthBlueprintStream(
                objective: String,
                followersCurrent: Long,
                viewsCurrent: Long,
                platforms: List<SocialPlatformMetrics>,
                queue: List<SocialPostingQueueItem>,
                onPartialJson: (String) -> Unit,
            ): Result<GrowthResearchBlueprint> = Result.failure(IllegalStateException("unused"))
        }
        var calls = 0
        val fakePublisher = object : MetaGraphPublisherClient {
            override suspend fun publishPostToFacebookPage(
                pageId: String,
                pageAccessToken: String,
                message: String,
                linkUrl: String?,
            ): Result<String> {
                calls++
                return if (calls == 2) {
                    Result.failure(IllegalStateException("Meta Graph rate limit test"))
                } else {
                    Result.success("${pageId}_post_$calls")
                }
            }
        }

        val vm = createViewModel(fakeGrowth, fakePublisher)

        // 1. Add a new Facebook connection and advance through all stages -> CONNECTED persists to Room
        vm.addFacebookConnectionTarget(
            name = "West Coast Bass Collective",
            connectionType = "Facebook Group",
            facebookUrl = "https://www.facebook.com/groups/westcoastbass",
            audienceEstimate = "140K members",
            introMessage = "Let's swap 432 Hz stems & Reels!",
        )
        val addedConn = vm.socialDashboardState.value.facebookConnections.first { it.name == "West Coast Bass Collective" }
        assertEquals(FacebookConnectionStatus.DISCOVERED, addedConn.status)

        vm.advanceFacebookConnectionStatus(addedConn.id)
        vm.advanceFacebookConnectionStatus(addedConn.id)
        vm.advanceFacebookConnectionStatus(addedConn.id)

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            runBlocking {
                database.creatorLinkDao().getAllLinksOnce()
                    .any { it.badge == "FB CONN" && it.title == "West Coast Bass Collective" }
            }
        }

        // 2. Without token, Muse safely stages Approved posts without faking "Posted"
        vm.runMuseBatchPublish(pageId = "", pageAccessToken = "")
        val stagedReport = vm.socialDashboardState.value.lastMuseBatchReport
        assertNotNull(stagedReport)
        assertEquals("Guided Safe Batch Staging", stagedReport!!.modeLabel)
        assertEquals(0, stagedReport.publishedCount)
        assertTrue(vm.socialDashboardState.value.queueItems.none { it.status == "Posted" })

        // 3. Approve all Ready posts, then execute live batch via injected MetaGraphPublisherClient
        vm.approveAllReadyPostsForMuse()
        assertEquals(0, vm.socialDashboardState.value.queueItems.count { it.status == "Ready" })

        vm.runMuseBatchPublish(pageId = "777888", pageAccessToken = "test_runtime_token")
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            !vm.socialDashboardState.value.isRunningMuseBatch &&
                vm.socialDashboardState.value.lastMuseBatchReport?.modeLabel == "Live Meta Graph API Dispatch"
        }

        val liveReport = vm.socialDashboardState.value.lastMuseBatchReport!!
        assertEquals(7, liveReport.attemptedCount)
        assertEquals(6, liveReport.publishedCount)
        assertEquals(1, liveReport.blockedOrFailedCount)
        assertEquals(6, vm.socialDashboardState.value.queueItems.count { it.status == "Posted" })
        assertEquals(1, vm.socialDashboardState.value.queueItems.count { it.status == "Approved" })
    }

    @Test
    fun socialFollowerDashboardSection_renders2MGrowthConnectionsAndMuseAutoPostTabs() {
        val stateHolder = mutableStateOf(SocialFollowerDashboardState())
        var ranResearch = false
        var addedConnName: String? = null
        var approvedAll = false
        var ranMuseBatch = false

        composeRule.setContent {
            AnikaTheme {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    SocialFollowerDashboardSection(
                        state = stateHolder.value,
                        onSaveFacebookInstagramTotals = { _, _ -> },
                        onUpdateQueueItemStatus = { _, _ -> },
                        onAddQueueItem = { _, _ -> },
                        onCopyText = { _, _ -> },
                        onUpdateGrowthObjective = { obj ->
                            stateHolder.value = stateHolder.value.copy(growthObjectiveInput = obj)
                        },
                        onRun2MGrowthResearch = { ranResearch = true },
                        onAddFacebookConnectionTarget = { name, _, _, _, _ -> addedConnName = name },
                        onSelectMuseCodeTarget = { target ->
                            stateHolder.value = stateHolder.value.copy(selectedMuseCodeTarget = target)
                        },
                        onUpdateMusePageIdInput = { pid ->
                            stateHolder.value = stateHolder.value.copy(museTargetPageIdInput = pid)
                        },
                        onApproveAllReadyPostsForMuse = { approvedAll = true },
                        onRunMuseBatchPublish = { _, _ ->
                            ranMuseBatch = true
                            stateHolder.value = stateHolder.value.copy(
                                lastMuseBatchReport = MuseBatchPublishReport(
                                    executedAtUtc = "2026-12-03",
                                    modeLabel = "Guided Safe Batch Staging",
                                    attemptedCount = 3,
                                    publishedCount = 0,
                                    blockedOrFailedCount = 3,
                                    summary = "Staged 3 approved posts",
                                    perPostLogs = listOf("STAGED bl w job"),
                                ),
                            )
                        },
                    )
                }
            }
        }

        // Top Meta header shows Messenger input & 2M followers text
        composeRule.onNodeWithTag("messenger_views_input").performScrollTo().assertIsDisplayed()

        // 1. 2M AI Growth Tab
        composeRule.onNodeWithTag("subtab_GROWTH_2M").performScrollTo().performClick()
        composeRule.onNodeWithTag("growth_2m_progress_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("run_2m_growth_research_btn").performScrollTo().performClick()
        assertTrue(ranResearch)

        // 2. FB Connections Tab
        composeRule.onNodeWithTag("subtab_CONNECTIONS").performScrollTo().performClick()
        composeRule.onNodeWithTag("fb_connections_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("fb_conn_name_input").performScrollTo().performTextInput("Seattle Studio Creators")
        composeRule.onNodeWithTag("add_fb_connection_btn").performScrollTo().performClick()
        assertEquals("Seattle Studio Creators", addedConnName)

        // 3. Muse Auto-Post Tab
        composeRule.onNodeWithTag("subtab_MUSE_CODE").performScrollTo().performClick()
        composeRule.onNodeWithTag("muse_autoposter_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("approve_all_muse_btn").performScrollTo().performClick()
        assertTrue(approvedAll)

        composeRule.onNodeWithTag("muse_code_generator_card").performScrollTo()
        composeRule.onNodeWithTag("muse_code_target_PYTHON_BATCH_RUNNER").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("muse_code_header_title").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("New Muse Auto-Post Code (muse_autopublisher.py)").assertIsDisplayed()
        composeRule.onNodeWithTag("muse_generated_code_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("run_muse_autopost_btn").performScrollTo().performClick()
        assertTrue(ranMuseBatch)
        composeRule.onNodeWithTag("muse_batch_report_card").performScrollTo().assertIsDisplayed()
    }
}
