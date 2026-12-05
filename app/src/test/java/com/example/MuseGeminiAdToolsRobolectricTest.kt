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
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.AdCampaignBlueprint
import com.example.bridge.AdCampaignClient
import com.example.bridge.AdCampaignUiState
import com.example.bridge.AdCodeTarget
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

    private fun sampleBlueprint(): AdCampaignBlueprint = AdCampaignBlueprint(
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
    )

    @Test
    fun museAdCodeGenerator_producesAllFourExportFormatsSafely() {
        val bp = sampleBlueprint()

        val json = MuseAdCodeGenerator.generateAdCode(AdCodeTarget.META_ADS_JSON, bp)
        assertTrue(json.contains("\"campaign_name\": \"Feazer Burn 432 Hz Launch\""))
        assertTrue(json.contains("\"daily_budget_usd\": 75"))

        val csv = MuseAdCodeGenerator.generateAdCode(AdCodeTarget.META_ADS_CSV, bp)
        assertTrue(csv.contains("Campaign Name,Objective,Daily Budget"))
        assertTrue(csv.contains("Feazer Burn 432 Hz Launch"))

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

        vm.injectAdToQueue(success.blueprint)
        assertTrue(
            vm.socialDashboardState.value.queueItems.any {
                it.title.contains("Feazer Burn 432 Hz Launch") && it.postTo == "Facebook + Instagram Ads"
            },
        )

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
    fun socialFollowerDashboardSection_adsTabRendersAndSwitchesExportTargets() {
        val stateHolder = mutableStateOf(
            SocialFollowerDashboardState(
                adCampaignState = AdCampaignUiState.Success(sampleBlueprint()),
            ),
        )
        var injected = false
        var copiedFileName: String? = null

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    SocialFollowerDashboardSection(
                        state = stateHolder.value,
                        onSaveFacebookInstagramTotals = { _, _ -> },
                        onUpdateQueueItemStatus = { _, _ -> },
                        onAddQueueItem = { _, _ -> },
                        onCopyText = { label, _ -> copiedFileName = label },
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

        composeRule.onNodeWithTag("ad_code_target_PYTHON_AD_RUNNER").performScrollTo().performClick()
        composeRule.onNodeWithTag("copy_ad_code_btn").performScrollTo().performClick()
        assertEquals("anika_ad_deployer.py", copiedFileName)

        composeRule.onNodeWithTag("inject_ad_to_queue_btn").performScrollTo().performClick()
        assertTrue(injected)
    }
}
