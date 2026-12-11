package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.analytics.UniversalAdOpsEngine
import com.example.bridge.AdCampaignBlueprint
import com.example.bridge.AdCampaignClient
import com.example.bridge.AdCampaignUiState
import com.example.bridge.MetaAccountAuthorizationStatus
import com.example.bridge.MetaAdsExecutorClient
import com.example.bridge.MetaCampaignInsightsSnapshot
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.ui.AnikaViewModel
import com.example.ui.screens.UniversalAdvertisingOpsScreen
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class UniversalAdvertisingOpsRobolectricTest {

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

    private fun createTestViewModel(): AnikaViewModel {
        val fakeAdClient = object : AdCampaignClient {
            override suspend fun generateAdCampaignStream(
                topicOrTrack: String,
                targetBudgetUsd: Double,
                onPartialJson: (String) -> Unit,
            ): Result<AdCampaignBlueprint> {
                onPartialJson("{\"campaignTitle\":\"Feazer Burn Live\"}")
                return Result.success(
                    AdCampaignBlueprint(
                        campaignTitle = "Feazer Burn 432 Hz Studio Push",
                        modelUsed = "gemini-4-hydrogen",
                        objectiveSummary = "Scale 3-second Reels retention on Meta.",
                        targetAudience = "Audio Engineers & Electronic Music Fans",
                        placementAllocations = listOf("Instagram Reels", "Facebook Feed"),
                        hookOptions = listOf("Wait for 432 Hz drop at 0:03"),
                        primaryAdText = "Stream Feazer Burn now.",
                        adHeadline = "Feazer Burn • 432 Hz",
                        callToAction = "LISTEN_NOW",
                        dailyBudgetUsd = targetBudgetUsd,
                        estimatedReach = "90K - 180K/day",
                        generatedAtUtc = "2026-12-11T10:00:00Z",
                        isApprovedByLeonard = false,
                    ),
                )
            }
        }
        val fakeMetaClient = object : MetaAdsExecutorClient {
            override suspend fun createPausedCampaign(
                adAccountId: String,
                accessToken: String,
                blueprint: AdCampaignBlueprint,
            ): Result<String> = Result.success("meta_paused_camp_101")

            override suspend fun validateAdAccountToken(
                adAccountId: String,
                accessToken: String,
            ): Result<MetaAccountAuthorizationStatus> = Result.success(
                MetaAccountAuthorizationStatus(
                    adAccountId = "act_998877",
                    isAuthorized = true,
                    accountName = "ANIKA INC Ads",
                    currency = "USD",
                    statusDetail = "Verified via Graph API v21.0",
                    checkedAtUtc = "2026-12-11T10:01:00Z",
                ),
            )

            override suspend fun fetchCampaignInsights(
                campaignId: String,
                accessToken: String,
            ): Result<MetaCampaignInsightsSnapshot> = Result.success(
                MetaCampaignInsightsSnapshot(
                    campaignId = campaignId,
                    impressions = 42_500L,
                    reach = 31_200L,
                    clicks = 1_890L,
                    spendUsd = 68.40,
                    conversions = 94L,
                    attributedRevenueUsd = 420.0,
                    isLiveProviderData = true,
                    fetchedAtUtc = "2026-12-11T10:02:00Z",
                    providerNote = "Live Meta Graph API v21.0 Insights",
                ),
            )
        }
        val store = ViewModelStore()
        viewModelStores.add(store)
        return ViewModelProvider(
            store,
            AnikaViewModel.Factory(
                repository = repository,
                adCampaignClient = fakeAdClient,
                metaAdsExecutorClient = fakeMetaClient,
            ),
        )[AnikaViewModel::class.java]
    }

    @Test
    fun adOpsEngine_computesAggregatesAndMetrics() {
        val aggregates = UniversalAdOpsEngine.defaultCampaignAggregates()
        assertTrue(aggregates.isNotEmpty())
        aggregates.forEach { agg ->
            assertTrue(agg.blueprint.campaignTitle.isNotBlank())
            assertTrue(agg.blueprint.dailyBudgetUsd > 0.0)
            assertTrue(agg.adSet.adSetId.isNotBlank())
            assertTrue(agg.ads.isNotEmpty())
        }
        val totalSpend = aggregates.sumOf { it.attributionMetrics.trackedSpendUsd }
        val totalRevenue = aggregates.sumOf { it.attributionMetrics.attributedRevenueUsd }
        assertTrue(totalSpend > 0.0)
        assertTrue(totalRevenue > 0.0)
    }

    @Test
    fun adOpsScreen_rendersWorkflow_leonardApprovalAnimation_andMetaInsights() {
        var backClicked = false
        val vm = createTestViewModel()

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                UniversalAdvertisingOpsScreen(
                    viewModel = vm,
                    onNavigateBack = { backClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("universal_advertising_ops_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("ad_ops_metrics_card").assertIsDisplayed()
        composeRule.onNodeWithText("Universal Ad Operations Center").assertIsDisplayed()

        // Generate campaign via FAB + Gemini dialog
        composeRule.onNodeWithTag("ad_ops_fab_create").performClick()
        composeRule.onNodeWithText("Generate New Ad Campaign via Gemini").assertIsDisplayed()
        composeRule.onNodeWithTag("trigger_gemini_ad_gen_button").performClick()

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.socialDashboardState.value.adCampaignState is AdCampaignUiState.Success
        }

        // Leonard approval gate clears verification and reveals animated slide-and-fade banner
        composeRule.onNodeWithTag("ad_ops_list").performScrollToNode(hasTestTag("ad_ops_approve_active_btn"))
        composeRule.onNodeWithTag("ad_ops_approve_active_btn").performClick()
        composeRule.onNodeWithTag("ad_ops_list").performScrollToNode(hasTestTag("leonard_approval_success_banner"))
        composeRule.onNodeWithTag("leonard_approval_success_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Verification Cleared • Approved by Leonard Garcia").assertIsDisplayed()

        // Verify Meta Account & fetch Live Insights with ephemeral token (zero token persistence)
        val ephemeralTok = "ephemeral_meta_token_xyz"
        composeRule.onNodeWithTag("ad_ops_list").performScrollToNode(hasTestTag("ad_ops_account_input"))
        composeRule.onNodeWithTag("ad_ops_account_input").performTextInput("act_998877")
        composeRule.onNodeWithTag("ad_ops_token_input").performTextInput(ephemeralTok)
        composeRule.onNodeWithTag("ad_ops_verify_account_btn").performClick()
        composeRule.onNodeWithTag("ad_ops_fetch_insights_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            vm.socialDashboardState.value.adInsightsSnapshot != null &&
                vm.socialDashboardState.value.adAccountAuthorization != null
        }
        composeRule.onNodeWithTag("ad_ops_list").performScrollToNode(hasTestTag("ad_ops_live_insights_card"))
        composeRule.onNodeWithTag("ad_ops_live_insights_card").assertIsDisplayed()
        assertFalse(vm.socialDashboardState.value.toString().contains(ephemeralTok))

        // Scroll to campaign card, inspect & close dialog
        composeRule.onNodeWithTag("ad_ops_list").performScrollToNode(hasTestTag("ad_campaign_card_0"))
        composeRule.onNodeWithTag("ad_campaign_card_0").performClick()
        composeRule.onNodeWithTag("close_ad_dialog_button").performClick()

        // Back button check
        composeRule.onNodeWithTag("ad_ops_back_button").performClick()
        assertTrue(backClicked)
    }
}
