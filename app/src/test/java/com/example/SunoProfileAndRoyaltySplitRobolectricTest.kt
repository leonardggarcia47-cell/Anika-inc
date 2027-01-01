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
import com.example.media.IpReturnClassification
import com.example.media.SplitPresetKind
import com.example.media.SunoAuthorshipMode
import com.example.media.SunoAutoIpConversionInput
import com.example.media.SunoAutoIpConverterEngine
import com.example.media.SunoPlanTier
import com.example.media.SunoProfileAndRoyaltySplitEngine
import com.example.ui.components.SunoRoyaltySplitBuildSection
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseIpRoyaltyContractEngine
import com.example.wallet.LeonardGarciaRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SunoProfileAndRoyaltySplitRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_suno_royalty_splits_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("anika_suno_auto_ip_v1", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun sunoProfileSync_parsesOpenGraphAndHydratedTracksFromAnikaInc() {
        val mockHtml = """
            <html>
            <head>
              <title>@anikainc | Suno</title>
              <meta property="og:title" content="@anikainc on Suno" />
              <meta property="og:description" content="Official Suno profile for Anika Incorporated — master mind, purple monster & 432 Hz studio cuts." />
            </head>
            <body>
              <script>{"id":"11111111-2222-4333-8444-555555555555","title":"anika frequency blueprint"}</script>
            </body>
            </html>
        """.trimIndent()

        val transport = object : ConnectionHttpTransport {
            override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse =
                RawHttpResponse(code = 200, body = mockHtml, latencyMs = 24L)

            override suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String>): RawHttpResponse =
                RawHttpResponse(code = 200, body = "{}", latencyMs = 10L)
        }

        val res = runBlocking {
            SunoProfileAndRoyaltySplitEngine.fetchLiveSunoProfileOrSong(
                context = context,
                targetUrl = "https://suno.com/@anikainc",
                transport = transport,
            )
        }

        assertTrue(res.reachable)
        assertEquals(200, res.httpCode)
        assertEquals("@anikainc on Suno", res.ogTitle)
        assertEquals(1, res.discoveredTracks.size)
        assertEquals("anika frequency blueprint", res.discoveredTracks.first().title)

        val catalog = SunoProfileAndRoyaltySplitEngine.loadCatalogTracks(context)
        assertTrue(catalog.any { it.title == "master mind" })
        assertTrue(catalog.any { it.title == "purple monster" })
        assertTrue(catalog.any { it.title == "anika frequency blueprint" })
    }

    @Test
    fun sunoRoyaltySplitEngine_complianceWaterfallBase8453And20LedgerAudit_workCorrectly() {
        val parties = SunoProfileAndRoyaltySplitEngine.presetParties(SplitPresetKind.ANIKA_ENSEMBLE_STANDARD)

        // Free tier blocks commercial clearance + Pure AI blocks PRO/MLC
        val blocked = SunoProfileAndRoyaltySplitEngine.computeRoyaltyWaterfall(
            parties = parties,
            grossRevenueUsd = 1000.0,
            distributorFeeBps = 1500,
            masterPoolShareBps = 5000,
            planTier = SunoPlanTier.FREE_NON_COMMERCIAL,
            authorshipMode = SunoAuthorshipMode.PURE_AI_PROMPT_ONLY,
        )
        assertFalse(blocked.commercialCleared)
        assertFalse(blocked.proEligible)
        assertTrue(blocked.isFullyBalanced)

        // Build full Base 8453 split artifact on Pro Commercial + Hybrid Human Lyrics/Vocals
        val build = SunoProfileAndRoyaltySplitEngine.buildSunoRoyaltySplitBuild(
            context = context,
            trackTitle = "master mind",
            sunoUrl = "https://suno.com/@anikainc",
            planTier = SunoPlanTier.PRO_COMMERCIAL,
            authorshipMode = SunoAuthorshipMode.HYBRID_HUMAN_LYRICS_VOCALS,
            isrcCode = "US-ANK-26-00001",
            parties = parties,
            grossRevenueUsd = 4000.0,
            distributorFeeBps = 1500,
            masterPoolShareBps = 5000,
        )

        assertTrue(build.waterfall.commercialCleared)
        assertTrue(build.waterfall.proEligible)
        assertTrue(build.waterfall.isFullyBalanced)
        assertEquals(600.0, build.waterfall.distributorFeeUsd, 0.01)
        assertEquals(1700.0, build.waterfall.masterPoolUsd, 0.01)
        assertEquals(1700.0, build.waterfall.publishingPoolUsd, 0.01)
        assertTrue(BaseIpRoyaltyContractEngine.isValidAddress(build.predictedBaseSplitAddress))
        assertTrue(build.solidityContractSource.contains("pragma solidity"))
        assertTrue(build.splitSheetMarkdown.contains("https://suno.com/@anikainc"))
        assertTrue(build.ddexCwrJson.contains("anika.suno.royalty.split.ddex_cwr.v1"))
        assertTrue(build.webPortalHtml.contains("https://suno.com/@anikainc"))
        assertTrue(build.createSplitCalldataHex.startsWith("0x"))

        // Export bridge to RoyaltyProfitExportEngine CSV
        val exportPayload = SunoProfileAndRoyaltySplitEngine.buildExportPayload(build)
        val csvDoc = RoyaltyProfitExportEngine.buildDocument(exportPayload, ExportFormat.CSV, "suno_test")
        assertTrue(csvDoc.content.contains("master mind"))

        // Infra binding + 21-ledger audit verification
        assertTrue(AnikaToolsInfraUiState.defaultAgentTools().any { it.id == "tool_suno_royalty_split_builder" })
        assertTrue(AnikaToolsInfraUiState.defaultAgentTools().any { it.id == "tool_suno_auto_ip_converter" })
        assertTrue(AnikaToolsInfraUiState.defaultAgentTools().any { it.id == "tool_cartoon_movie_studio_factory" })
        assertTrue(AnikaToolsInfraUiState.defaultAgentTools().any { it.id == "tool_studio_build_connections_write_perms" })
        val splitChain = SunoProfileAndRoyaltySplitEngine.verifySunoSplitBuildChain(context)
        assertTrue(splitChain.isIntact)
        assertEquals(1, splitChain.totalRecords)

        val audit = OfficialAndroidSuiteEngine.runFullSuiteAudit(context)
        assertEquals(23, audit.ledgers.size)
        assertTrue(audit.allChainsIntact)
        assertTrue(audit.ledgers.any { it.ledgerId == "suno_royalty_split_builds" })
        assertTrue(audit.ledgers.any { it.ledgerId == "suno_auto_ip_assets" })
        assertTrue(audit.ledgers.any { it.ledgerId == "studio_write_permissions" })
        assertTrue(audit.ledgers.any { it.ledgerId == "cartoon_movie_productions" })
    }

    @Test
    fun sunoAutoIpConverterEngine_syncsAndReturnsEachSongAsCreatorIpAsset() {
        val mockTransport = object : ConnectionHttpTransport {
            override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse =
                RawHttpResponse(
                    code = 200,
                    body = """<html><head><meta property="og:title" content="@anikainc on Suno"/></head><body><script>{"id":"22222222-3333-4444-8555-666666666666","title":"new creator anthem"}</script></body></html>""",
                    latencyMs = 19L,
                )

            override suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String>): RawHttpResponse =
                RawHttpResponse(200, "{}", 10L)
        }

        // Batch sync + auto-convert every song on @anikainc into returned Creator IP Assets
        val batch = runBlocking {
            SunoAutoIpConverterEngine.syncAndAutoConvertCatalogToCreatorIp(
                context = context,
                transport = mockTransport,
                creatorFullName = LeonardGarciaRegistry.VALIDATOR_FULL_NAME,
                creatorWalletAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                secondaryRoyaltyBps = 1250,
            )
        }
        assertEquals(8, batch.newlyConvertedAssets.size) // 7 seeded + 1 newly discovered live song
        assertTrue(batch.newlyConvertedAssets.any { it.songTitle == "new creator anthem" })

        val sample = batch.newlyConvertedAssets.first()
        assertTrue(sample.commercialCleared)
        assertEquals(IpReturnClassification.FULL_COMMERCIAL_AND_HYBRID_IP, sample.classification)
        assertEquals(64, sample.contentFingerprintSha256.length)
        assertTrue(sample.uccArticle12CerId.startsWith("CER-8453-"))
        assertTrue(sample.c2paProvenanceManifestJson.contains("c2pa.mastered"))
        assertTrue(sample.uscoFilingDisclosureText.contains("Material Excluded"))
        assertTrue(sample.mintIpAssetCalldataHex.startsWith(BaseIpRoyaltyContractEngine.functionSelector("mintIpAsset(address,string,uint96)")))
        assertTrue(BaseIpRoyaltyContractEngine.isValidAddress(sample.predictedBaseIpContractAddress))

        // Verify Free-tier blocking gate for non-commercial tracks
        val freeTrack = SunoProfileAndRoyaltySplitEngine.seededCatalogTracks().first()
            .copy(trackId = "free_demo", planTier = SunoPlanTier.FREE_NON_COMMERCIAL, authorshipMode = SunoAuthorshipMode.PURE_AI_PROMPT_ONLY)
        val blocked = SunoAutoIpConverterEngine.convertSongToCreatorIp(
            context = context,
            input = SunoAutoIpConversionInput(track = freeTrack),
        )
        assertFalse(blocked.commercialCleared)
        assertEquals(IpReturnClassification.BLOCKED_FREE_TIER_NO_IP_ASSIGNMENT, blocked.classification)

        // Portfolio CSV export & SHA-256 chain integrity
        val portfolioCsv = RoyaltyProfitExportEngine.buildDocument(
            SunoAutoIpConverterEngine.buildPortfolioExportPayload(context),
            ExportFormat.CSV,
            "suno_ip_test",
        )
        assertTrue(portfolioCsv.content.contains("CREATOR_IP_RETURNED"))

        val ipChain = SunoAutoIpConverterEngine.verifySunoAutoIpChain(context)
        assertTrue(ipChain.isIntact)
        assertEquals(9, ipChain.totalRecords)
    }

    @Test
    fun sunoRoyaltySplitBuildSection_allFourTabsInteractiveEndToEnd() {
        val openedUrls = mutableListOf<String>()
        val copied = mutableListOf<Pair<String, String>>()
        val fakeTransport = object : ConnectionHttpTransport {
            override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse =
                RawHttpResponse(
                    code = 200,
                    body = """<html><head><meta property="og:title" content="@anikainc on Suno"/></head></html>""",
                    latencyMs = 15L,
                )

            override suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String>): RawHttpResponse =
                RawHttpResponse(200, "{}", 10L)
        }

        composeRule.setContent {
            AnikaTheme {
                SunoRoyaltySplitBuildSection(
                    finOsState = AnikaFinOsUiState(),
                    onCopyText = { l, t -> copied.add(l to t) },
                    onOpenUrl = { openedUrls.add(it) },
                    transport = fakeTransport,
                )
            }
        }

        // Tab 1: Sync live https://suno.com/@anikainc + Open Browser
        composeRule.onNodeWithTag("suno_split_lazy_list").performScrollToNode(hasTestTag("suno_sync_btn"))
        composeRule.onNodeWithTag("suno_sync_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suno_split_lazy_list").performScrollToNode(hasTestTag("suno_sync_result_card"))
        composeRule.onNodeWithTag("suno_sync_result_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("suno_split_lazy_list").performScrollToNode(hasTestTag("suno_open_browser_btn"))
        composeRule.onNodeWithTag("suno_open_browser_btn").performScrollTo().performClick()
        assertEquals(listOf("https://suno.com/@anikainc"), openedUrls)

        // Tab 2: Auto Song -> Creator IP Conversion
        composeRule.onNodeWithTag("suno_tab_auto_ip").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suno_split_lazy_list").performScrollToNode(hasTestTag("suno_convert_one_ip_btn"))
        composeRule.onNodeWithTag("suno_convert_one_ip_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suno_split_lazy_list").performScrollToNode(hasTestTag("suno_ip_export_csv_btn"))
        composeRule.onNodeWithTag("suno_ip_export_csv_btn").performScrollTo().performClick()
        assertTrue(copied.any { it.first.contains("suno_creator_ip_portfolio") })

        // Tab 3: Royalty Split Builder
        composeRule.onNodeWithTag("suno_tab_builder").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suno_split_lazy_list").performScrollToNode(hasTestTag("suno_build_split_btn"))
        composeRule.onNodeWithTag("suno_build_split_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suno_split_lazy_list").performScrollToNode(hasTestTag("suno_waterfall_card"))
        composeRule.onNodeWithTag("suno_waterfall_card").performScrollTo().assertIsDisplayed()

        // Tab 4: Base 8453 & Split Sheet Artifacts
        composeRule.onNodeWithTag("suno_tab_artifacts").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("suno_split_lazy_list").performScrollToNode(hasTestTag("suno_build_artifact_card"))
        composeRule.onNodeWithTag("suno_build_artifact_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("suno_copy_splitsheet_btn").performScrollTo().performClick()
        assertTrue(copied.any { it.first == "Music Split Sheet" })
    }
}
