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
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.FacebookPageBuildPackage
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
class FacebookAndHubBuildToolsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository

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
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun facebookPageBuildPackage_hasHonestDefaultsAndChecklist() {
        val pkg = FacebookPageBuildPackage()
        assertEquals("Anika Inc", pkg.pageName)
        assertEquals("Musician / Media Company", pkg.category)
        assertEquals("bl w job", pkg.firstReelTitle)
        assertTrue(pkg.firstReelHashtags.contains("#AnikaInc"))
        assertFalse(pkg.hasManageablePageAccess)
        assertTrue(pkg.accessStatus.contains("no manageable Page"))
        assertEquals(6, pkg.checklist.size)
        assertEquals(0, pkg.completedChecklistCount)
        assertTrue(pkg.toShareableSummary().contains("ANIKA INCORPORATED"))
    }

    @Test
    fun viewModel_facebookIntegrationAndSixHubBuildToolsWorkEndToEnd() {
        val vm = AnikaViewModel(repository = repository)

        // 1. Toggle checklist step and update package copy
        vm.toggleFacebookChecklistStep("fb_chk_media")
        assertEquals(1, vm.socialDashboardState.value.facebookPagePackage.completedChecklistCount)

        vm.updateFacebookPagePackage(
            pageName = "Anika Inc",
            category = "Musician / Media Company",
            shortBio = "Anika Inc is Leonard Garcia's music & media company.",
            aboutText = "Original songs, full videos, and creator tools from Leonard Garcia.",
            pinnedPostDraft = "Building in public across every platform.",
            firstReelCaption = "Leonard Garcia — bl w job. Full song energy.",
            firstReelHashtags = "#AnikaInc #LeonardGarcia #Music #Reels",
        )
        assertEquals(
            "Anika Inc is Leonard Garcia's music & media company.",
            vm.socialDashboardState.value.facebookPagePackage.shortBio,
        )

        // 2. Honest access check
        vm.runFacebookPageAccessCheck()
        val afterCheck = vm.socialDashboardState.value
        assertFalse(afterCheck.facebookPagePackage.hasManageablePageAccess)
        assertNotNull(afterCheck.lastInjectedHubToolOutput)
        assertTrue(afterCheck.lastInjectedHubToolOutput!!.contains("No manageable Page token connected"))

        // 3. Inject Facebook package via Tool 5 (fb_page_injector) -> Room CreatorLink + Social Queue
        vm.runHubBuildTool("fb_page_injector")
        composeRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            runBlocking {
                database.creatorLinkDao().getAllLinksOnce()
                    .any { it.badge == "FB PAGE" && it.title.contains("Anika Inc") }
            }
        }
        val persistedLinks = runBlocking { database.creatorLinkDao().getAllLinksOnce() }
        assertTrue(persistedLinks.any { it.badge == "FB PAGE" && it.url == "https://facebook.com/garciaaudit.org" })

        val afterInject = vm.socialDashboardState.value
        assertTrue(afterInject.queueItems.any { it.title == "bl w job — Facebook First Reel Package" && it.status == "Approved" })
        assertTrue(afterInject.queueItems.any { it.title == "Anika Inc — Pinned Launch Post" && it.status == "Ready" })
        assertTrue(afterInject.lastInjectedHubToolOutput!!.contains("FB PAGE INJECTOR"))
        assertTrue(afterInject.facebookPagePackage.completedChecklistCount >= 4)

        // 4. Run Tool 6 (hub_gateway_sync) & Verify Hub + Gateway Summary
        vm.runHubBuildTool("hub_gateway_sync")
        val afterSync = vm.socialDashboardState.value
        assertTrue(afterSync.lastInjectedHubToolOutput!!.contains("HUB SYNC & GATEWAY TOOL"))
        assertTrue(afterSync.lastInjectedHubToolOutput.orEmpty().contains("Google Technology Gateway"))

        // 5. Run remaining tools (1-4)
        vm.runHubBuildTool("hook_builder")
        assertTrue(vm.socialDashboardState.value.lastInjectedHubToolOutput!!.contains("HOOK BUILDER"))

        vm.runHubBuildTool("caption_builder")
        assertTrue(vm.socialDashboardState.value.lastInjectedHubToolOutput!!.contains("CAPTION BUILDER"))

        vm.runHubBuildTool("winner_detector")
        assertTrue(vm.socialDashboardState.value.lastInjectedHubToolOutput!!.contains("WINNER DETECTOR"))

        vm.runHubBuildTool("post_exporter")
        assertTrue(vm.socialDashboardState.value.lastInjectedHubToolOutput!!.contains("POST EXPORTER"))
    }

    @Test
    fun socialFollowerDashboardSection_facebookTabAndSixHubBuildToolsUi() {
        val stateHolder = mutableStateOf(SocialFollowerDashboardState())
        var checkedAccess = false
        var injectedToHub = false
        var openedUrl: String? = null
        val executedTools = mutableListOf<String>()

        composeRule.setContent {
            AnikaTheme {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    SocialFollowerDashboardSection(
                        state = stateHolder.value,
                        onSaveFacebookInstagramTotals = { _, _ -> },
                        onUpdateQueueItemStatus = { _, _ -> },
                        onAddQueueItem = { _, _ -> },
                        onCopyText = { _, _ -> },
                        onToggleFacebookChecklistStep = { stepId ->
                            val pkg = stateHolder.value.facebookPagePackage
                            stateHolder.value = stateHolder.value.copy(
                                facebookPagePackage = pkg.copy(
                                    checklist = pkg.checklist.map {
                                        if (it.id == stepId) it.copy(isCompleted = !it.isCompleted) else it
                                    },
                                ),
                            )
                        },
                        onSaveFacebookPagePackage = { _, _, _, _, _, _, _ -> },
                        onInjectFacebookPackageToHub = { injectedToHub = true },
                        onCheckFacebookPageAccess = { checkedAccess = true },
                        onOpenExternalUrl = { openedUrl = it },
                        onRunHubBuildTool = { toolId ->
                            executedTools.add(toolId)
                            stateHolder.value = stateHolder.value.copy(
                                lastInjectedHubToolOutput = "Executed $toolId cleanly",
                            )
                        },
                    )
                }
            }
        }

        // Switch to FB Page Build tab
        composeRule.onNodeWithTag("subtab_FACEBOOK").performScrollTo().performClick()
        composeRule.onNodeWithTag("fb_access_status_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("fb_check_access_btn").performScrollTo().performClick()
        assertTrue(checkedAccess)

        composeRule.onNodeWithTag("fb_open_profile_btn").performScrollTo().performClick()
        assertEquals("https://facebook.com/garciaaudit.org", openedUrl)

        composeRule.onNodeWithTag("fb_inject_hub_btn").performScrollTo().performClick()
        assertTrue(injectedToHub)

        composeRule.onNodeWithTag("fb_checklist_step_fb_chk_media").performScrollTo().performClick()
        composeRule.onNodeWithTag("fb_checklist_progress").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("1/6 complete").assertIsDisplayed()

        // Switch to 6 Hub Build Tools tab
        composeRule.onNodeWithTag("subtab_TOOLBOX").performScrollTo().performClick()
        composeRule.onNodeWithTag("hub_build_tools_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tool_hook_builder_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tool_caption_builder_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tool_winner_detector_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tool_post_exporter_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tool_fb_page_injector_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("tool_hub_gateway_sync_btn").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("tool_fb_page_injector_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("tool_hub_gateway_sync_btn").performScrollTo().performClick()
        assertEquals(listOf("fb_page_injector", "hub_gateway_sync"), executedTools)
        composeRule.onNodeWithTag("hub_tool_output_card").performScrollTo().assertIsDisplayed()
    }
}
