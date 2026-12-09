package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.MasterIpCategory
import com.example.nexus.MasterIpCatalogEngine
import com.example.nexus.RawBatchFileItem
import com.example.ui.screens.MasterIpCatalogScreen
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MasterIpCatalogRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: AnikaDatabase
    private lateinit var engine: MasterIpCatalogEngine

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = MasterIpCatalogEngine(
            masterCatalogDao = database.masterIpCatalogDao(),
            ipValuationDao = database.ipValuationDao(),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testMasterIpCatalog_seedsAll7Divisions() {
        runBlocking {
        engine.ensureSeeded()
        val allAssets = database.masterIpCatalogDao().getAllMasterIpAssetsOnce()

        // 1. Verify total asset count
        assertTrue("Expected at least 40 assets seeded across 7 divisions, found ${allAssets.size}", allAssets.size >= 40)

        // 2. Verify all 7 categories are represented
        val categories = allAssets.map { it.category }.toSet()
        assertEquals(7, categories.size)
        assertTrue(categories.contains(MasterIpCategory.SOFTWARE_PLATFORM.code))
        assertTrue(categories.contains(MasterIpCategory.SOFTWARE_TOOL.code))
        assertTrue(categories.contains(MasterIpCategory.MUSIC_AUDIO.code))
        assertTrue(categories.contains(MasterIpCategory.ANIMATION_FILM.code))
        assertTrue(categories.contains(MasterIpCategory.VIDEO_MEDIA.code))
        assertTrue(categories.contains(MasterIpCategory.BLOCKCHAIN_INVENTION.code))
        assertTrue(categories.contains(MasterIpCategory.WRITTEN_IP.code))

        // 3. Verify specific historical assets
        val titles = allAssets.map { it.title }
        assertTrue("Missing ANIKA Nexus 5.0", titles.contains("ANIKA Nexus 5.0"))
        assertTrue("Missing HarmonicStemExporterTool", titles.contains("HarmonicStemExporterTool"))
        assertTrue("Missing 100 Bars", titles.contains("100 Bars"))
        assertTrue("Missing Gone (Master Cut)", titles.contains("Gone (Master Cut)"))
        assertTrue("Missing The Purple Monster Chronicles (Series)", titles.contains("The Purple Monster Chronicles (Series)"))
        assertTrue("Missing Facebook Video Catalog", titles.contains("Facebook Video Catalog"))
        assertTrue("Missing Base Network Integration", titles.contains("Base Network Integration"))
        assertTrue("Missing ANIKA NEXUS Architecture Whitepapers", titles.contains("ANIKA NEXUS Architecture Whitepapers"))
        }
    }

    @Test
    fun testMasterIpCatalog_tracksDualAccountOrigin() {
        runBlocking {
            engine.ensureSeeded()
            val allAssets = database.masterIpCatalogDao().getAllMasterIpAssetsOnce()
            val driveConfig = database.masterIpCatalogDao().getDualDriveConfigOnce()

            assertNotNull(driveConfig)
            assertEquals("leonardggarcia47@gmail.com", driveConfig?.account1Email)
            assertEquals("anika.creative.drive@gmail.com", driveConfig?.account2Email)

            // Audio assets belong to Account 1
            val audioAssets = allAssets.filter { it.category == MasterIpCategory.MUSIC_AUDIO.code }
            assertTrue(audioAssets.isNotEmpty())
            audioAssets.forEach {
                assertEquals("ACCOUNT_1_AUDIO", it.accountSource)
                assertEquals("leonardggarcia47@gmail.com", it.sourceAccountEmail)
            }

            // Software, Videos, Cartoons, and Docs belong to Account 2
            val nonAudioAssets = allAssets.filter { it.category != MasterIpCategory.MUSIC_AUDIO.code }
            assertTrue(nonAudioAssets.isNotEmpty())
            nonAudioAssets.forEach {
                assertEquals("ACCOUNT_2_VIDEO_DOCS", it.accountSource)
                assertEquals("anika.creative.drive@gmail.com", it.sourceAccountEmail)
            }
        }
    }

    @Test
    fun testMasterIpCatalog_duplicateDetectionPreservesVersions() {
        runBlocking {
            engine.ensureSeeded()
            val existing = database.masterIpCatalogDao().getAllMasterIpAssetsOnce()

            // 1. Analyze a new alternate cut of an existing track (e.g. 100 Bars)
            val analysisAltCut = engine.analyzeDuplicateOrVersion(
                filename = "100_Bars_Acapella_Stem.wav",
                candidateTitle = "100 Bars (Acapella Vocal Stem)",
                existingAssets = existing,
            )
            assertTrue(analysisAltCut.isDuplicate)
            assertEquals("PRESERVED_AS_ALTERNATE_VERSION", analysisAltCut.duplicateResolution)
            assertEquals("cluster-100-bars", analysisAltCut.canonicalClusterId)

            // 2. Analyze a completely new unique asset
            val analysisUnique = engine.analyzeDuplicateOrVersion(
                filename = "New_Experimental_Track_432Hz.wav",
                candidateTitle = "New Experimental Track",
                existingAssets = existing,
            )
            assertFalse(analysisUnique.isDuplicate)
            assertEquals("UNIQUE_ORIGINAL", analysisUnique.duplicateResolution)

            // 3. Batch intake preserves both master cut and alternate cut
            val batch = engine.processBatchIntake(
                accountSource = "ACCOUNT_1_AUDIO",
                sourceEmail = "leonardggarcia47@gmail.com",
                category = MasterIpCategory.MUSIC_AUDIO,
                files = listOf(
                    RawBatchFileItem(
                        filename = "100_Bars_Alternate_Cut.wav",
                        fileFormat = "WAV 24-bit 48kHz",
                        durationOrSize = "3m 45s / 42.0 MB",
                        creationDate = "2026-12-07",
                        declaredValueUsd = 300_000.0,
                        subcategory = "Alternate Cut",
                    )
                ),
            )
            assertEquals(1, batch.totalItems)
            assertEquals(1, batch.versionsPreserved)

            // Verify the original "100 Bars" master and the new "100 Bars Alternate Cut" both exist
            val updatedAssets = database.masterIpCatalogDao().getAllMasterIpAssetsOnce()
            val barsCluster = updatedAssets.filter { it.canonicalClusterId == "cluster-100-bars" }
            assertTrue("Cluster should have at least 2 versions preserved", barsCluster.size >= 2)
        }
    }

    @Test
    fun testMasterIpCatalog_protectsOwnerDeclaredValuationAuthority() {
        runBlocking {
            engine.ensureSeeded()
            val asset = database.masterIpCatalogDao().getAllMasterIpAssetsOnce().first { it.title == "100 Bars" }

            // Owner declared value is strictly set
            val originalVal = asset.ownerDeclaredValueUsd
            assertTrue(originalVal > 0.0)

            // Owner updates valuation
            val newDeclaredVal = 1_850_000.0
            val newAskingPrice = 2_200_000.0
            engine.updateOwnerDeclaredValue(asset.id, newDeclaredVal, newAskingPrice)

            val updated = database.masterIpCatalogDao().getMasterIpAssetById(asset.id)
            assertNotNull(updated)
            assertEquals(newDeclaredVal, updated?.ownerDeclaredValueUsd ?: 0.0, 0.01)
            assertEquals(newAskingPrice, updated?.ownerAskingPriceUsd ?: 0.0, 0.01)
            assertEquals(newDeclaredVal * 0.55, updated?.collateralLtvLimitUsd ?: 0.0, 0.01)

            // Check that IP Valuation Dao received the synced update
            val ipValuationAsset = database.ipValuationDao().getIpAssetsOnce().find { it.id == asset.id }
            assertNotNull(ipValuationAsset)
            assertEquals(newDeclaredVal, ipValuationAsset?.ownerAssignedValueUsd ?: 0.0, 0.01)
        }
    }

    @Test
    fun testMasterIpCatalog_exportsValidIpLiquidatorJson() {
        runBlocking {
            engine.ensureSeeded()
            val jsonStr = engine.exportMasterCatalogToIpLiquidatorJson()
            assertTrue(jsonStr.isNotBlank())

            val root = JSONObject(jsonStr)
            assertEquals("Leonard Garcia", root.getString("catalogOwner"))
            assertEquals("Anika Incorporated", root.getString("organization"))
            assertTrue(root.getInt("totalAssetsCount") >= 40)
            assertTrue(root.getDouble("totalOwnerDeclaredValueUsd") > 10_000_000.0)

            val assetsArray = root.getJSONArray("assets")
            assertTrue(assetsArray.length() >= 40)
            val firstItem = assetsArray.getJSONObject(0)
            assertTrue(firstItem.has("title"))
            assertTrue(firstItem.has("creatorAttribution"))
            assertTrue(firstItem.has("ownerDeclaredValueUsd"))
            assertTrue(firstItem.has("accountSource"))
        }
    }

    @Test
    fun testMasterIpCatalog_composeUiRendersAndSwitchesTabs() {
        runBlocking {
            engine.ensureSeeded()
            val assets = database.masterIpCatalogDao().getAllMasterIpAssetsOnce()
            val config = database.masterIpCatalogDao().getDualDriveConfigOnce()
            val batches = database.masterIpCatalogDao().observeIngestionBatches().first()

            composeTestRule.setContent {
                AnikaTheme {
                    MasterIpCatalogScreen(
                        assets = assets,
                        dualDriveConfig = config,
                        ingestionBatches = batches,
                        onUpdateOwnerValue = { _, _, _ -> },
                        onRunBatchIntake = { _, _, _, _ -> },
                        onSyncIpLiquidator = {},
                        onExportJson = { "{}" },
                        onNavigateBack = {},
                        onOpenIpValuation = {},
                    )
                }
            }

            // Verify Header and Summary Card
            composeTestRule.onNodeWithText("ANIKA INC — MASTER IP CATALOG").assertIsDisplayed()
            composeTestRule.onNodeWithText("7 Intellectual-Property Divisions & Dual Google Drive Register").assertIsDisplayed()
            composeTestRule.onNodeWithText("TOTAL ASSETS").assertIsDisplayed()
            composeTestRule.onNodeWithText("OWNER-DECLARED VALUE").assertIsDisplayed()

            // Verify Tab switching
            composeTestRule.onNodeWithTag("catalog_tab_1").performClick()
            composeTestRule.onNodeWithText("Dual Google Drive Account Ingestion Engine").assertIsDisplayed()
            composeTestRule.onNodeWithText("Email / Drive Account 1: Audio & Music").assertIsDisplayed()

            composeTestRule.onNodeWithTag("catalog_tab_2").performClick()
            composeTestRule.onNodeWithText("Duplicate Detection & Version Preservation Matrix").assertIsDisplayed()

            composeTestRule.onNodeWithTag("catalog_tab_3").performClick()
            composeTestRule.onNodeWithText("IP-LIQUIDATOR Bridge & Master Export").assertIsDisplayed()
            composeTestRule.onNodeWithTag("master_ip_export_list").performScrollToNode(hasTestTag("sync_ip_liquidator_btn"))
            composeTestRule.onNodeWithTag("sync_ip_liquidator_btn").assertExists()
            composeTestRule.onNodeWithTag("master_ip_export_list").performScrollToNode(hasTestTag("export_json_btn"))
            composeTestRule.onNodeWithTag("export_json_btn").assertExists()
        }
    }
}
