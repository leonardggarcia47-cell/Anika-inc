package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.androidtools.OfficialAndroidSuiteEngine
import com.example.bridge.AnikaToolsInfraUiState
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.RawHttpResponse
import com.example.export.ExportFormat
import com.example.export.RoyaltyProfitExportEngine
import com.example.finos.AnikaFinOsUiState
import com.example.media.AnikaCartoonMovieStudioPipelineEngine
import com.example.media.StudioFormatKind
import com.example.media.StudioProductionSpec
import com.example.media.StudioWritePermissionInput
import com.example.media.StudioWriteScope
import com.example.ui.components.CartoonMovieStudioSection
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BASE_MAINNET_CHAIN_ID
import com.example.wallet.BaseIpRoyaltyContractEngine
import com.example.wallet.LeonardGarciaRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CartoonMovieStudioPipelineRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_cartoon_movie_studio_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun studioWritePermissions_grantEnforceAndRevoke_worksCorrectly() {
        // Initial state: no grants
        val initialGrants = AnikaCartoonMovieStudioPipelineEngine.loadStudioWriteGrants(context)
        assertTrue(initialGrants.isEmpty())

        // Check permission without grant -> Denied
        val initialCheck = AnikaCartoonMovieStudioPipelineEngine.checkWritePermission(
            context,
            StudioWriteScope.WRITE_STORYBOARD_AND_VIDEO_RENDER,
        )
        assertFalse(initialCheck.allowed)

        // Grant scoped permissions
        val grant = AnikaCartoonMovieStudioPipelineEngine.grantStudioWritePermission(
            context = context,
            input = StudioWritePermissionInput(
                operatorName = LeonardGarciaRegistry.VALIDATOR_FULL_NAME,
                studioDivision = "Anika Cartoons & Feature Motion Pictures",
                allowedScopes = setOf(
                    StudioWriteScope.READ_STUDIO_CATALOG,
                    StudioWriteScope.WRITE_STORYBOARD_AND_VIDEO_RENDER,
                    StudioWriteScope.WRITE_STUDIO_BUILD_CONNECTIONS,
                    StudioWriteScope.WRITE_USCO_C2PA_AND_IP_DEED,
                ),
            ),
        )
        assertEquals("ACTIVE", grant.status)
        assertTrue(grant.recordSha256.length == 64)

        // Check permission with active grant -> Allowed
        val authorizedCheck = AnikaCartoonMovieStudioPipelineEngine.checkWritePermission(
            context,
            StudioWriteScope.WRITE_STORYBOARD_AND_VIDEO_RENDER,
        )
        assertTrue(authorizedCheck.allowed)
        assertEquals(grant.grantId, authorizedCheck.activeGrant?.grantId)

        // Permission not granted -> Denied
        val publishCheck = AnikaCartoonMovieStudioPipelineEngine.checkWritePermission(
            context,
            StudioWriteScope.PUBLISH_MOVIE_DISTRIBUTION,
        )
        assertFalse(publishCheck.allowed)

        // Verify hash chain
        val chain = AnikaCartoonMovieStudioPipelineEngine.verifyStudioWritePermissionsChain(context)
        assertTrue(chain.isIntact)
        assertEquals(1, chain.totalRecords)

        // Revoke grant
        val revokedList = AnikaCartoonMovieStudioPipelineEngine.revokeStudioWritePermission(context, grant.grantId)
        val revokedGrant = revokedList.first { it.grantId == grant.grantId }
        assertEquals("REVOKED", revokedGrant.status)

        val revokedCheck = AnikaCartoonMovieStudioPipelineEngine.checkWritePermission(
            context,
            StudioWriteScope.WRITE_STORYBOARD_AND_VIDEO_RENDER,
        )
        assertFalse(revokedCheck.allowed)
    }

    @Test
    fun studioBuildConnections_toggleProbeAndCustomWire_enforcesPermissions() {
        val initialNodes = AnikaCartoonMovieStudioPipelineEngine.loadBuildConnections(context)
        assertEquals(6, initialNodes.size)
        assertTrue(initialNodes.any { it.connectionId == "conn_ondevice_mediacodec" })
        assertTrue(initialNodes.any { it.connectionId == "conn_cartoon_cel_engine" })
        assertTrue(initialNodes.any { it.connectionId == "conn_cloud_run_studio_bridge" })

        // Toggle without write permission -> Fails
        val toggleFail = AnikaCartoonMovieStudioPipelineEngine.toggleBuildConnection(
            context,
            "conn_ondevice_mediacodec",
            false,
        )
        assertTrue(toggleFail.isFailure)

        // Grant connection write permissions
        AnikaCartoonMovieStudioPipelineEngine.grantStudioWritePermission(
            context = context,
            input = StudioWritePermissionInput(
                allowedScopes = setOf(StudioWriteScope.WRITE_STUDIO_BUILD_CONNECTIONS),
            ),
        )

        // Toggle with permission -> Succeeds
        val toggleSuccess = AnikaCartoonMovieStudioPipelineEngine.toggleBuildConnection(
            context,
            "conn_ondevice_mediacodec",
            false,
        )
        assertTrue(toggleSuccess.isSuccess)
        assertFalse(toggleSuccess.getOrThrow().first { it.connectionId == "conn_ondevice_mediacodec" }.isEnabled)

        // Add custom connection
        val addRes = AnikaCartoonMovieStudioPipelineEngine.addCustomBuildConnection(
            context = context,
            name = "Blender Cloud Rendering Node",
            endpointOrModule = "https://studio-render.anikainc.example/v1",
            capabilitySummary = "Offloads 4K cartoon frames to decentralized render cluster.",
        )
        assertTrue(addRes.isSuccess)
        assertEquals(7, addRes.getOrThrow().size)

        // Probe connection
        val mockTransport = object : ConnectionHttpTransport {
            override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse =
                RawHttpResponse(code = 200, body = "{\"status\":\"LIVE_STUDIO\"}", latencyMs = 18L)
            override suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String>): RawHttpResponse =
                RawHttpResponse(code = 200, body = "{}", latencyMs = 12L)
        }
        val probed = runBlocking {
            AnikaCartoonMovieStudioPipelineEngine.probeBuildConnection(
                context = context,
                connectionId = "conn_cloud_run_studio_bridge",
                transport = mockTransport,
            )
        }
        val cloudNode = probed.first { it.connectionId == "conn_cloud_run_studio_bridge" }
        assertTrue(cloudNode.lastStatus.startsWith("LIVE_HTTPS_200"))
        assertEquals(18L, cloudNode.lastLatencyMs)
    }

    @Test
    fun cartoonCelSynthesizer_andMovieTurnoutPipeline_generatesFilesAnd23LedgerSuite() {
        // Grant full studio permissions
        val grant = AnikaCartoonMovieStudioPipelineEngine.grantStudioWritePermission(
            context = context,
            input = StudioWritePermissionInput(
                operatorName = LeonardGarciaRegistry.VALIDATOR_FULL_NAME,
                allowedScopes = StudioWriteScope.entries.toSet(),
                allowRealMp4DiskWrite = true,
            ),
        )

        // 1. Synthesize cartoon cel keyframes
        val scenes = AnikaCartoonMovieStudioPipelineEngine.defaultCartoonScenes(
            "Anika & The Base Guardians",
            StudioFormatKind.CARTOON_SERIES_EPISODE,
        )
        assertEquals(4, scenes.size)

        val slides = AnikaCartoonMovieStudioPipelineEngine.generateCartoonCelKeyframePngs(
            context = context,
            title = "Anika & The Base Guardians",
            formatKind = StudioFormatKind.CARTOON_SERIES_EPISODE,
            scenes = scenes,
        )
        assertEquals(4, slides.size)
        slides.forEach { s ->
            assertNotNull(s.imageUriString)
            val path = s.imageUriString!!.removePrefix("file://")
            val f = File(path)
            assertTrue("Generated PNG cel should exist at $path", f.exists())
            assertTrue("PNG cel should have non-zero bytes", f.length() > 0)
        }

        // 2. Turn out complete studio movie production package
        val spec = StudioProductionSpec(
            title = "Anika & The Base Guardians",
            episodeOrReelCode = "S01E01",
            formatKind = StudioFormatKind.CARTOON_SERIES_EPISODE,
            logline = "Anika animated heroes unite 432 Hz SoundLab and Base 8453 into cinema reels.",
            scenes = scenes,
            estimatedBudgetOrValueUsd = 45_000.0,
            secondaryRoyaltyBps = 1000,
        )

        val outcome = runBlocking {
            AnikaCartoonMovieStudioPipelineEngine.turnOutStudioMoviePackage(
                context = context,
                spec = spec,
            )
        }
        assertTrue(outcome.success)
        val rec = outcome.record
        assertNotNull(rec)
        assertEquals("Anika & The Base Guardians", rec!!.title)
        assertEquals("S01E01", rec.episodeOrReelCode)
        assertEquals(StudioFormatKind.CARTOON_SERIES_EPISODE, rec.formatKind)
        assertEquals(grant.grantId, rec.grantId)
        assertTrue(rec.mintFilmIpCalldataHex.startsWith("0x"))
        assertTrue(BaseIpRoyaltyContractEngine.isValidAddress(rec.predictedBaseFilmContract))
        assertTrue(rec.c2paProvenanceJson.contains("anika.c2pa.video.provenance.v2"))
        assertTrue(rec.uscoMotionPictureDisclosure.contains("USCO MOTION PICTURE"))
        assertTrue(rec.studioDistributionManifestJson.contains("Anika Inc. Cartoon & Movie Treasury"))

        // 3. Verify ledger chain
        val movieChain = AnikaCartoonMovieStudioPipelineEngine.verifyMovieProductionLedgerChain(context)
        assertTrue(movieChain.isIntact)
        assertEquals(1, movieChain.totalRecords)

        // 4. Verify CSV export payload
        val exportPayload = AnikaCartoonMovieStudioPipelineEngine.buildStudioExportPayload(context)
        val csvDoc = RoyaltyProfitExportEngine.buildDocument(exportPayload, ExportFormat.CSV, "anika_cartoons_test")
        assertTrue(csvDoc.content.contains("Anika & The Base Guardians (S01E01)"))
        assertTrue(csvDoc.content.contains("C2PA_VERIFIED"))

        // 5. Official Android Suite 23-ledger audit check
        val fullAudit = OfficialAndroidSuiteEngine.runFullSuiteAudit(context)
        assertEquals(23, fullAudit.ledgers.size)
        assertTrue(fullAudit.allChainsIntact)
        assertTrue(fullAudit.ledgers.any { it.ledgerId == "studio_write_permissions" })
        assertTrue(fullAudit.ledgers.any { it.ledgerId == "cartoon_movie_productions" })

        // Check agent tools catalog in AnikaToolsInfra
        assertTrue(AnikaToolsInfraUiState.defaultAgentTools().any { it.id == "tool_cartoon_movie_studio_factory" })
        assertTrue(AnikaToolsInfraUiState.defaultAgentTools().any { it.id == "tool_studio_build_connections_write_perms" })
    }

    @Test
    fun cartoonMovieStudioSection_allFourTabsInteractiveEndToEnd() {
        val state = AnikaFinOsUiState()
        val copied = mutableListOf<Pair<String, String>>()
        var videoMakerCalls = 0

        composeRule.setContent {
            AnikaTheme {
                CartoonMovieStudioSection(
                    finOsState = state,
                    onCopyText = { label, text -> copied.add(label to text) },
                    onOpenVideoProductionMaker = { videoMakerCalls++ },
                    onOpenExportCenter = {},
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Initial Video Factory Tab
        composeRule.onNodeWithTag("studio_tab_factory").assertIsDisplayed()
        composeRule.onNodeWithTag("studio_title_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("studio_turn_out_video_btn").performScrollTo().assertIsDisplayed()

        // 2. Switch to Write Permissions Tab and grant write permissions
        composeRule.onNodeWithTag("studio_tab_permissions").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_grant_write_perm_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        val grants = AnikaCartoonMovieStudioPipelineEngine.loadStudioWriteGrants(context)
        assertEquals(1, grants.size)
        assertEquals("ACTIVE", grants.first().status)

        // 3. Switch to Build Connections Tab and probe
        composeRule.onNodeWithTag("studio_tab_connections").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_conn_card_conn_ondevice_mediacodec").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("studio_probe_conn_conn_ondevice_mediacodec").assertExists()

        // 4. Return to Video Factory and turn out cartoon video
        composeRule.onNodeWithTag("studio_tab_factory").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_turn_out_video_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            AnikaCartoonMovieStudioPipelineEngine.loadMoviePackages(context).isNotEmpty()
        }

        val prods = AnikaCartoonMovieStudioPipelineEngine.loadMoviePackages(context)
        assertEquals(1, prods.size)

        // 5. Switch to Studio Vault & IP Tab
        composeRule.onNodeWithTag("studio_tab_vault").performScrollTo().performClick()
        composeRule.waitForIdle()
        val prodId = prods.first().productionId
        composeRule.onNodeWithTag("studio_vault_card_$prodId").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("studio_copy_c2pa_$prodId").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(copied.any { it.first.contains("C2PA") })

        composeRule.onNodeWithTag("studio_chain_footer").assertIsDisplayed()
    }
}
