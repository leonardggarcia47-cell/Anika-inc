package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.nexus.IpValuationUiState
import com.example.nexus.MusicAssetRegistryEngine
import com.example.nexus.MusicAssetRegistryUiState
import com.example.nexus.UniversalIpValuationEngine
import com.example.ui.screens.IpValuationComparisonScreen
import com.example.ui.screens.MusicAssetRegistryScreen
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MusicAssetRegistryAndComparisonRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var musicEngine: MusicAssetRegistryEngine
    private lateinit var ipValuationEngine: UniversalIpValuationEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        musicEngine = MusicAssetRegistryEngine(db.musicAssetDao())
        ipValuationEngine = UniversalIpValuationEngine(db.ipValuationDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun musicAssetRegistry_preservesOriginalSourceAndStoresIntegratedTrackWithCredits() = runBlocking {
        musicEngine.ensureSeeded()

        val assets = db.musicAssetDao().getMusicAssetsOnce()
        assertEquals(2, assets.size)

        val integrated = assets.firstOrNull { it.id == MusicAssetRegistryEngine.INTEGRATED_ASSET_ID }
        val original = assets.firstOrNull { it.id == MusicAssetRegistryEngine.ORIGINAL_SOURCE_ASSET_ID }
        assertNotNull(integrated)
        assertNotNull(original)

        assertEquals("Anika Inc — Southern West Coast Heavy", integrated!!.trackTitle)
        assertEquals("Leonard, Anika, Sara, Nevaeh", integrated.artistCredits)
        assertEquals("Leonard Garcia", integrated.catalogOwner)
        assertEquals("Anika Incorporated", integrated.organization)
        assertEquals("432 Hz / 528 Hz", integrated.frequencyReferences)
        assertFalse(integrated.isBlockchainRecorded)
        assertFalse(integrated.isCopyrightRegistered)
        assertFalse(integrated.isValuationCertified)

        val arrangements = db.musicAssetDao().getArrangementsForAssetOnce(integrated.id)
        assertEquals(2, arrangements.size)
        assertTrue(arrangements.any { it.isSourceOriginal && it.arrangementType == "SOURCE_ORIGINAL" })
        assertTrue(arrangements.any { !it.isSourceOriginal && it.arrangementType == "INTEGRATED_ARRANGEMENT" })

        val credits = db.musicAssetDao().getContributorCreditsForAssetOnce(integrated.id)
        assertEquals(6, credits.size)
        val names = credits.map { it.contributorName }.toSet()
        assertTrue(names.containsAll(listOf("Leonard Garcia", "Anika", "Sara", "Nevaeh", "Muse", "Anika Inc")))

        // Add alternate cut & verify original preserved source arrangement stays intact
        musicEngine.addAlternateArrangement(
            assetId = integrated.id,
            title = "Instrumental Club Mix (96 BPM)",
            performers = "Muse / Anika Inc",
            lyricsText = "[Instrumental Cut — Bass & 808 Only]",
            productionNotes = "Sub-bass + 432 Hz resonance mix",
        )
        val updatedArrangements = db.musicAssetDao().getArrangementsForAssetOnce(integrated.id)
        assertEquals(3, updatedArrangements.size)
        assertTrue(updatedArrangements.any { it.isSourceOriginal })

        // Attach audio master reference & verify SHA-256 + revision logged
        val updatedMaster = musicEngine.attachAudioMaster(
            assetId = integrated.id,
            uriString = "content://com.example.provider/audio/southern_west_coast_heavy.wav",
            format = "WAV",
        )
        assertNotNull(updatedMaster)
        assertEquals("WAV", updatedMaster!!.audioFormat)
        assertFalse(updatedMaster.isBlockchainRecorded)

        val revisions = db.musicAssetDao().getRevisionsForAssetOnce(integrated.id)
        assertTrue(revisions.size >= 3)

        val exportJson = musicEngine.buildExportJson(integrated.id)
        assertNotNull(exportJson)
        assertTrue(exportJson!!.contains("Southern West Coast Heavy"))
        assertTrue(exportJson.contains("Leonard Garcia"))
        assertTrue(exportJson.contains("\"isBlockchainRecorded\": false"))
    }

    @Test
    fun ipValuationComparisonScreen_displaysOwnerAssignedVsMarketComparableValues() {
        val state = runBlocking {
            ipValuationEngine.ensureSeeded()
            IpValuationUiState(
                ipAssets = db.ipValuationDao().getIpAssetsOnce(),
                comparableTransactions = db.ipValuationDao().getComparableTransactionsOnce(),
                valuationMethods = emptyList(),
            )
        }

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                IpValuationComparisonScreen(
                    state = state,
                    onSelectAsset = {},
                    onUpdateOwnerValue = { _, _, _ -> },
                    onAddComparableTransaction = { _, _, _, _, _, _, _, _, _ -> },
                    onGenerateReport = {},
                    onOpenFullWorkbench = {},
                    onDismissMessages = {},
                )
            }
        }

        composeRule.onNodeWithTag("ip_comparison_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Owner-Assigned vs Market-Comparable Values").assertIsDisplayed()
        composeRule.onNodeWithTag("ip_comparison_totals_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ip_comparison_list").performScrollToNode(hasText("$1,250,000.00"))
        composeRule.onAllNodesWithText("$1,250,000.00").onFirst().assertExists()
        composeRule.onAllNodesWithText("$1,150,000.00").onFirst().assertExists()
    }

    @Test
    fun musicAssetRegistryScreen_displaysIntegratedTrackAndHonestStatusBadges() {
        val state = runBlocking {
            musicEngine.ensureSeeded()
            val assets = db.musicAssetDao().getMusicAssetsOnce()
            val integrated = assets.first { it.id == MusicAssetRegistryEngine.INTEGRATED_ASSET_ID }
            MusicAssetRegistryUiState(
                musicAssets = assets,
                selectedAssetId = integrated.id,
                arrangements = db.musicAssetDao().getArrangementsForAssetOnce(integrated.id),
                contributorCredits = db.musicAssetDao().getContributorCreditsForAssetOnce(integrated.id),
                revisions = db.musicAssetDao().getRevisionsForAssetOnce(integrated.id),
                royalties = db.musicAssetDao().getRoyaltiesForAssetOnce(integrated.id),
            )
        }

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                MusicAssetRegistryScreen(
                    state = state,
                    onSelectTab = {},
                    onSelectAsset = {},
                    onAttachAudioMaster = { _, _, _ -> },
                    onUpdateMetadata = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onAddAlternateArrangement = { _, _, _, _, _ -> },
                    onRecordRoyaltyEntry = { _, _, _, _, _ -> },
                    onExportJson = {},
                    onStageInIpValuation = { _, _, _, _, _ -> },
                    onOpenUrl = {},
                    onCopyText = { _, _ -> },
                    onOpenIpComparison = {},
                    onOpenSoundLab = {},
                    onDismissMessages = {},
                )
            }
        }

        composeRule.onNodeWithTag("music_asset_registry_screen").assertIsDisplayed()
        composeRule.onAllNodesWithText("Anika Inc — Southern West Coast Heavy").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Artists: Leonard, Anika, Sara, Nevaeh").assertIsDisplayed()
        composeRule.onNodeWithTag("music_registry_list").performScrollToNode(hasText("Blockchain: Not Recorded"))
        composeRule.onNodeWithText("Blockchain: Not Recorded").assertExists()
    }
}
