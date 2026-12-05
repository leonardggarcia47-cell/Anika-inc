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
import com.example.bridge.AdAttributionMetrics
import com.example.bridge.AdAuditLogEntry
import com.example.bridge.AdCampaignBlueprint
import com.example.bridge.AdCampaignClient
import com.example.bridge.AdCampaignUiState
import com.example.bridge.AdCodeTarget
import com.example.bridge.AdExecutionReport
import com.example.bridge.MetaAdsExecutorClient
import com.example.bridge.MuseAdCodeGenerator
import com.example.data.local.AnikaDatabase
import com.example.data.model.SocialFollowerDashboardState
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
class MuseGeminiAdToolsRobolectricTest {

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

    private fun sampleBlueprint(approved: Boolean = false): AdCampaignBlueprint = AdCampaignBlueprint(
        campaignTitle = "Feazer Burn 432 Hz Launch",
        modelUsed = "gemini-4-hydrogen",
        objectiveSummary = "Drive high-retention 3s Reels views to Suno @anikainc and Messenger ANIKA.",
        targetAudience = "Electronic & Bass Producers, 18-38, US/UK/CA",
        placementAllocations = listOf("Instagram Reels (55%)", "Facebook Feed Video (30%)", "Messenger Sponsored (15%)"),
        hookOptions = listOf(
            "Wait for the 432 Hz sub drop at 0:03.",
            "Why most studio masters sound flat on phone speakers.",
            "Studio stem breakdown of Feazer Burn.",
        ),
        primaryAdText = "Stream 'feazer burn' in full 432 Hz studio clarity. Reply ANIKA for stems.",
        adHeadline = "Feazer Burn • 432 Hz Master",
        callToAction = "Listen Now",
        dailyBudgetUsd = 75.0,
        estimatedReach = "90K - 180K views / day",
        generatedAtUtc = "2026-12-04T22:00:00Z",
        isApprovedByLeonard = approved,
    )

    @Test
    fun museAdCodeGenerator_producesAllFourExportFormatsSafely() {
        val bp = sampleBlueprint(approved = true)

        val json = MuseAdCodeGenerator.generateAdCode(AdCodeTarget.META_ADS_JSON, bp)
        assertTrue(json.contains("\"campaign_name\": \"Feazer Burn 432 Hz Launch\""))
        assertTrue(json.contains("\"status\": \"PAUSED\""))
        assertTrue(json.contains("\"leonard_approved\": true"))
        assertTrue(json.contains("\"daily_budget_usd\": 75"))

        val csv = MuseAdCodeGenerator.generateAdCode(AdCodeTarget.META_ADS_CSV, bp)
        assertTrue(csv.contains("Campaign Name,Objective,Daily Budget"))
        assertTrue(csv.contains("Feazer Burn 432 Hz Launch"))
        assertTrue(csv.contains("\"YES\""))

        val py = MuseAdCodeGenerator.generateAdCode(AdCodeTarget.PYTHON_AD_RUNNER, bp)
        assertTrue(py.contains("\"status\": \"PAUSED\""))
        assertTrue(py.contains("META_ADS_ACCESS_TOKEN"))

        val node = MuseAdCodeGenerator.generateAdCode(AdCodeTarget.NODE_AD_DISPATCHER, bp)
        assertTrue(node.contains("process.env.META_ADS_ACCESS_TOKEN"))
    }

    @Test
    fun viewModel_geminiAdCampaignStreamsInjectsAndReportsErrors() {
        var shouldFail = false
        val fakeAdClient = object : AdCampaignClient {
            override suspend fun generateAdCampaignStream(
                topicOrTrack: String,
                targetBudgetUsd: Double,
                onPartialJson: (String) -> Unit,
            ): Result<AdCampaignBlueprint> {
                onPartialJson("{\"campaignTitle\":\"Feazer Burn\"")
                if (shouldFail) {
                    return Result.failure(IllegalStateException("App Check attestation unavailable"))
                }
                return Result.success(sampleBlueprint().copy(dailyBudgetUsd = targetBudgetUsd))
            }
        }
        val store = ViewModelStore()
        viewModelStores.add(store)
        val vm = androidx.lifecycle.ViewModelProvider(
            store,
            AnikaViewModel.Factory(repository = repository, adCampaignClient = fakeAdClient),
        )[AnikaViewModel::class.java]

        vm.runGeminiAdCampaign("Feazer Burn 432 Hz Reels Push", 75.0)
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.socialDashboardState.value.adCampaignState is AdCampaignUiState.Success
        }
        val success = vm.socialDashboardState.value.adCampaignState as AdCampaignUiState.Success
        assertEquals("Feazer Burn 432 Hz Launch", success.blueprint.campaignTitle)
        assertEquals(75.0, success.blueprint.dailyBudgetUsd, 0.01)
        assertFalse(success.blueprint.isApprovedByLeonard)

        vm.injectAdToQueue(success.blueprint)
        val injectedItem = vm.socialDashboardState.value.queueItems.firstOrNull {
            it.title.contains("Feazer Burn 432 Hz Launch") && it.postTo == "Facebook + Instagram Ads"
        }
        assertNotNull(injectedItem)
        assertEquals("Ready", injectedItem!!.status)

        shouldFail = true
        vm.runGeminiAdCampaign("Failure Case", 50.0)
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.socialDashboardState.value.adCampaignState is AdCampaignUiState.Error
        }
        val error = vm.socialDashboardState.value.adCampaignState as AdCampaignUiState.Error
        assertTrue(error.message.contains("App Check"))
    }

    @Test
    fun viewModel_enforcesLeonardApprovalGate_executesPausedAndLogsAuditWithoutStoringSecrets() {
        var executorCallCount = 0
        val fakeAdClient = object : AdCampaignClient {
            override suspend fun generateAdCampaignStream(
                topicOrTrack: String,
                targetBudgetUsd: Double,
                onPartialJson: (String) -> Unit,
            ): Result<AdCampaignBlueprint> {
                return Result.success(sampleBlueprint().copy(dailyBudgetUsd = targetBudgetUsd))
            }
        }
        val fakeMetaAdsExecutor = object : MetaAdsExecutorClient {
            override suspend fun createPausedCampaign(
                adAccountId: String,
                accessToken: String,
                blueprint: AdCampaignBlueprint,
            ): Result<String> {
                executorCallCount++
                assertEquals("act_987654321", adAccountId)
                assertEquals("ephemeral-secret-token-do-not-store", accessToken)
                assertTrue(blueprint.isApprovedByLeonard)
                return Result.success("meta_camp_2026_01")
            }
        }
        val store = ViewModelStore()
        viewModelStores.add(store)
        val vm = androidx.lifecycle.ViewModelProvider(
            store,
            AnikaViewModel.Factory(
                repository = repository,
                adCampaignClient = fakeAdClient,
                metaAdsExecutorClient = fakeMetaAdsExecutor,
            ),
        )[AnikaViewModel::class.java]

        vm.runGeminiAdCampaign("Feazer Burn 432 Hz", 75.0)
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.socialDashboardState.value.adCampaignState is AdCampaignUiState.Success
        }

        // Unapproved campaign execution must be blocked
        vm.executeMetaAdCampaign("act_987654321", "ephemeral-secret-token-do-not-store")
        assertEquals(0, executorCallCount)
        assertEquals("BLOCKED_UNAPPROVED", vm.socialDashboardState.value.lastAdExecutionReport?.status)
        assertTrue(vm.socialDashboardState.value.adAuditLog.any { it.action == "BLOCKED_UNAPPROVED" })

        // Approve campaign via Leonard Gate
        vm.approveActiveAdCampaign()
        val approvedState = vm.socialDashboardState.value.adCampaignState as AdCampaignUiState.Success
        assertTrue(approvedState.blueprint.isApprovedByLeonard)
        assertTrue(vm.socialDashboardState.value.adAuditLog.any { it.action == "LEONARD_APPROVED" })

        // Injecting after approval marks queue item as Approved
        vm.injectAdToQueue(approvedState.blueprint)
        val approvedQueueItem = vm.socialDashboardState.value.queueItems.first {
            it.title.contains("Feazer Burn 432 Hz Launch")
        }
        assertEquals("Approved", approvedQueueItem.status)

        // Blank token stages safely as PAUSED without external network call
        vm.executeMetaAdCampaign("act_987654321", "")
        assertEquals(0, executorCallCount)
        assertEquals("STAGED_PAUSED", vm.socialDashboardState.value.lastAdExecutionReport?.status)
        assertTrue(vm.socialDashboardState.value.adAuditLog.any { it.action == "STAGED_PAUSED" })

        // Valid runtime token calls MetaAdsExecutorClient and never persists token in state or audit log
        val ephemeralToken = "ephemeral-secret-token-do-not-store"
        vm.executeMetaAdCampaign("act_987654321", ephemeralToken)
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.socialDashboardState.value.lastAdExecutionReport?.status == "EXECUTED_PAUSED"
        }
        assertEquals(1, executorCallCount)
        assertEquals("meta_camp_2026_01", vm.socialDashboardState.value.lastAdExecutionReport?.remoteCampaignId)
        assertTrue(vm.socialDashboardState.value.adAuditLog.any { it.action == "EXECUTED_META_API" })
        val serializedState = vm.socialDashboardState.value.toString()
        assertFalse(serializedState.contains(ephemeralToken))
    }

    @Test
    fun viewModel_attributionMetricsAndRejectionOfNegativeDeltas() {
        val store = ViewModelStore()
        viewModelStores.add(store)
        val vm = androidx.lifecycle.ViewModelProvider(
            store,
            AnikaViewModel.Factory(repository = repository),
        )[AnikaViewModel::class.java]

        // Negative values must be rejected without modifying state
        vm.recordAdAttributionEvent(-10.0, 1000L, 50L, 2L, 30.0)
        assertEquals(0.0, vm.socialDashboardState.value.adAttributionMetrics.trackedSpendUsd, 0.001)
        assertTrue(vm.socialDashboardState.value.adAuditLog.isEmpty())

        // Valid batch computes CPM, CTR, and ROAS accurately
        vm.recordAdAttributionEvent(
            spendDeltaUsd = 25.0,
            viewsDelta = 10_000L,
            clicksDelta = 420L,
            conversionsDelta = 18L,
            revenueDeltaUsd = 60.0,
        )
        val metrics = vm.socialDashboardState.value.adAttributionMetrics
        assertEquals(25.0, metrics.trackedSpendUsd, 0.001)
        assertEquals(10_000L, metrics.attributedViews)
        assertEquals(420L, metrics.attributedClicks)
        assertEquals(18L, metrics.attributedConversions)
        assertEquals(60.0, metrics.attributedRevenueUsd, 0.001)
        assertEquals(2.50, metrics.cpmUsd, 0.01) // (25 / 10000) * 1000 = 2.50
        assertEquals(4.20, metrics.ctrPercent, 0.01) // (420 / 10000) * 100 = 4.20
        assertEquals(2.40, metrics.roasMultiplier, 0.01) // 60 / 25 = 2.40
        assertTrue(vm.socialDashboardState.value.adAuditLog.any { it.action == "ATTRIBUTION_LOGGED" })
    }

    @Test
    fun socialFollowerDashboardSection_adsTabRendersGovernanceAttributionAndAuditControls() {
        val stateHolder = mutableStateOf(
            SocialFollowerDashboardState(
                adCampaignState = AdCampaignUiState.Success(sampleBlueprint(approved = false)),
                lastAdExecutionReport = AdExecutionReport(
                    executedAtUtc = "2026-12-04T22:05:00Z",
                    modeLabel = "Guided Safe Staging (PAUSED)",
                    campaignTitle = "Feazer Burn 432 Hz Launch",
                    remoteCampaignId = null,
                    status = "STAGED_PAUSED",
                    summary = "Staged in PAUSED state.",
                ),
                adAttributionMetrics = AdAttributionMetrics(
                    trackedSpendUsd = 25.0,
                    attributedViews = 10_000L,
                    attributedClicks = 420L,
                    attributedConversions = 18L,
                    attributedRevenueUsd = 60.0,
                ),
                adAuditLog = listOf(
                    AdAuditLogEntry(
                        id = "audit_1",
                        timestampUtc = "2026-12-04T22:00:00Z",
                        action = "GENERATED_GEMINI",
                        actor = "gemini-4-hydrogen",
                        detail = "Generated unapproved campaign.",
                    ),
                ),
            ),
        )
        var injected = false
        var copiedFileName: String? = null
        var approveClicked = false
        var executedAccount: String? = null
        var executedToken: String? = null
        var attributionLogged = false

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    SocialFollowerDashboardSection(
                        state = stateHolder.value,
                        onSaveFacebookInstagramTotals = { _, _ -> },
                        onUpdateQueueItemStatus = { _, _ -> },
                        onAddQueueItem = { _, _ -> },
                        onCopyText = { label, _ -> copiedFileName = label },
                        onUpdateAdAccountId = { acc ->
                            stateHolder.value = stateHolder.value.copy(adAccountIdInput = acc)
                        },
                        onApproveAdCampaign = {
                            approveClicked = true
                            val bp = (stateHolder.value.adCampaignState as AdCampaignUiState.Success).blueprint
                            stateHolder.value = stateHolder.value.copy(
                                adCampaignState = AdCampaignUiState.Success(bp.copy(isApprovedByLeonard = true)),
                            )
                        },
                        onExecuteAdCampaign = { account, token ->
                            executedAccount = account
                            executedToken = token
                        },
                        onRecordAdAttribution = { _, _, _, _, _ ->
                            attributionLogged = true
                        },
                        onSelectAdCodeTarget = { target ->
                            stateHolder.value = stateHolder.value.copy(selectedAdCodeTarget = target)
                        },
                        onInjectAdToQueue = { injected = true },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("subtab_ADS").performScrollTo().performClick()
        composeRule.onNodeWithTag("muse_gemini_ad_campaign_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ad_campaign_result_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Feazer Burn 432 Hz Launch").assertIsDisplayed()
        composeRule.onNodeWithText("NEEDS APPROVAL").assertIsDisplayed()

        // Approve via Leonard gate
        composeRule.onNodeWithTag("approve_ad_campaign_btn").performScrollTo().performClick()
        assertTrue(approveClicked)
        composeRule.onNodeWithText("LEONARD APPROVED").assertIsDisplayed()

        // Enter Ad Account ID + Token & Execute
        composeRule.onNodeWithTag("ad_account_id_input").performScrollTo().performTextInput("act_555000")
        composeRule.onNodeWithTag("ad_token_input").performScrollTo().performTextInput("tok_live")
        composeRule.onNodeWithTag("execute_ad_campaign_btn").performScrollTo().performClick()
        assertEquals("act_555000", executedAccount)
        assertEquals("tok_live", executedToken)

        composeRule.onNodeWithTag("ad_execution_report_card").performScrollTo().assertIsDisplayed()

        // Code export & Queue injection
        composeRule.onNodeWithTag("ad_code_target_PYTHON_AD_RUNNER").performScrollTo().performClick()
        composeRule.onNodeWithTag("copy_ad_code_btn").performScrollTo().performClick()
        assertEquals("anika_ad_deployer.py", copiedFileName)

        composeRule.onNodeWithTag("inject_ad_to_queue_btn").performScrollTo().performClick()
        assertTrue(injected)

        // Attribution & Audit Log cards
        composeRule.onNodeWithTag("ad_attribution_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("record_ad_attribution_btn").performScrollTo().performClick()
        assertTrue(attributionLogged)

        composeRule.onNodeWithTag("ad_audit_log_card").performScrollTo().assertIsDisplayed()
    }
}
