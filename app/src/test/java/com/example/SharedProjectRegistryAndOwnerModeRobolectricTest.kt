package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.AiDevCenterSection
import com.example.data.repository.AnikaRepository
import com.example.nexus.AiDevCenterUiState
import com.example.nexus.SharedProjectAssetRegistry
import com.example.ui.screens.AiDeveloperCenterScreen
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
class SharedProjectRegistryAndOwnerModeRobolectricTest {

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
            aiDevPlatformDao = database.aiDevPlatformDao(),
            universalAssetMobilityDao = database.universalAssetMobilityDao(),
        )
        runBlocking {
            repository.ensureSeeded()
            repository.ensureAiDevPlatformSeeded()
        }
    }

    @After
    fun tearDown() {
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        database.close()
    }

    @Test
    fun syncDevProjectsWithIpLiquidator_linksOwnershipSourceFilesVersionsBuildsAndValuations() = runBlocking {
        // Generate an AI build report first so build history counts appear on project cards
        val toolRes = repository.executeAiDevTool("ai_run_unit_tests", "AnikaProvenanceHelper", "ANIKA AUDITOR")
        assertTrue(toolRes.isSuccess)

        val syncedProjects = repository.syncDevProjectsWithIpLiquidator()
        assertTrue(syncedProjects.isNotEmpty())
        assertTrue(syncedProjects.all { it.isLinkedToIpLiquidator })
        assertTrue(syncedProjects.all { it.owner.contains("Leonard Garcia") })
        assertTrue(syncedProjects.all { it.sourceFilePaths.isNotEmpty() })
        assertTrue(syncedProjects.all { it.declaredValuationUsd > 0.0 })
        assertTrue(syncedProjects.any { it.buildTotalCount >= 1 && it.buildPassCount >= 1 })

        // Verify records exist in BOTH IP-LIQUIDATOR (VerifiedAssetDao) and Universal Asset Mobility DAO
        val verifiedAssets = database.verifiedAssetDao().getAllVerifiedAssetsOnce()
        assertTrue(verifiedAssets.any { it.statusBadge == "IP-LIQUIDATOR LINKED" })

        val uamAssets = database.universalAssetMobilityDao().getAllAssetsSnapshot()
        assertTrue(uamAssets.any { it.originApplication == "ANIKA_DEV_STUDIO" && it.ownerDeclaredValuationUsd > 0.0 })
    }

    @Test
    fun devStudio_enforcesOwnerSideEditingModel_overPublicShowcase() = runBlocking {
        val synced = repository.syncDevProjectsWithIpLiquidator()
        val initialState = AiDevCenterUiState(
            activeSection = AiDevCenterSection.SHARED_PROJECT_REGISTRY,
            isOwnerEditMode = true,
            sharedProjectAssets = synced,
            nativeAnalytics = SharedProjectAssetRegistry.computeNativeAnalytics(
                socialState = com.example.data.model.SocialFollowerDashboardState(),
                aiDevState = AiDevCenterUiState(sharedProjectAssets = synced),
                verifiedAssets = database.verifiedAssetDao().getAllVerifiedAssetsOnce(),
            ),
        )
        var uiState by mutableStateOf(initialState)

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                AiDeveloperCenterScreen(
                    state = uiState,
                    onSelectSection = { uiState = uiState.copy(activeSection = it) },
                    onSelectWorkspaceFile = {},
                    onSelectContract = {},
                    onExecuteTool = { _, _, _ -> },
                    onGenerateAiCode = { _, _, _ -> },
                    onBuildCustomTool = { _, _ -> },
                    onInspectContracts = {},
                    onGenerateContract = { _, _, _, _, _ -> },
                    onRunElevenGateLab = {},
                    onDeployContractWithWallet = {},
                    onVerifyContractReceipt = {},
                    onDiscoverBroadcastAssets = {},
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
                    onToggleOwnerMode = { isOwner -> uiState = uiState.copy(isOwnerEditMode = isOwner) },
                    onSyncSharedProjects = {},
                )
            }
        }

        // In Owner-Side mode, Shared Project Registry cards are visible and sync button is enabled
        composeRule.onNodeWithTag("shared_project_card_0").performScrollTo().assertIsDisplayed()
        assertTrue(uiState.isOwnerEditMode)

        // Switch to Public Showcase Mode
        composeRule.onNodeWithTag("ai_dev_mode_public").performScrollTo().performClick()
        assertEquals(false, uiState.isOwnerEditMode)
        composeRule.onNodeWithTag("ai_dev_public_showcase_banner").performScrollTo().assertIsDisplayed()

        // Mutating sync control is locked in Public Showcase mode while project previews remain visible
        composeRule.onNodeWithTag("sync_dev_projects_ip_liquidator_btn").performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithTag("shared_project_card_0").performScrollTo().assertIsDisplayed()

        // Native Analytics section renders usage, engagement, wallet, and IP accounting
        composeRule.onNodeWithTag("ai_dev_tab_native_analytics").performScrollTo().performClick()
        assertEquals(AiDevCenterSection.NATIVE_ANALYTICS, uiState.activeSection)
    }
}
