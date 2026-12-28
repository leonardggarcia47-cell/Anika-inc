package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.model.AnimatedVisualWorld
import com.example.data.model.VisualWorldFilter
import com.example.data.model.VisualWorldGridLayoutMode
import com.example.data.model.VisualWorldsUiState
import com.example.data.model.WorldMediaType
import com.example.ui.components.AnimatedVisualWorldsGridSection
import com.example.ui.components.FirebaseStorageSyncToolCard
import com.example.ui.components.SolfeggioFrequencyTunerCard
import com.example.ui.components.VisualWorldPlayerDialog
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnimatedVisualWorldsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun visualWorldsUiState_filtersCorrectly() {
        val state = VisualWorldsUiState()
        assertEquals(6, state.worlds.size)
        assertEquals(6, state.filteredWorlds.size)

        // Filter by animated GIFs
        val gifState = state.copy(activeFilter = VisualWorldFilter.ANIMATED_GIFS)
        assertTrue(gifState.filteredWorlds.all { it.mediaType == WorldMediaType.ANIMATED_GIF })
        assertTrue(gifState.filteredWorlds.size >= 4)

        // Filter by 432 Hz
        val freq432State = state.copy(activeFilter = VisualWorldFilter.FREQ_432HZ)
        assertTrue(freq432State.filteredWorlds.all { it.harmonicFrequency == "432 Hz" })

        // Filter by 528 Hz
        val freq528State = state.copy(activeFilter = VisualWorldFilter.FREQ_528HZ)
        assertTrue(freq528State.filteredWorlds.all { it.harmonicFrequency == "528 Hz" })

        // Tuned frequency filter
        val tunedState = state.copy(tunedFrequency = "963 Hz")
        assertEquals(1, tunedState.filteredWorlds.size)
        assertEquals("solfeggio_crown_gate", tunedState.filteredWorlds.first().id)
    }

    @Test
    fun animatedVisualWorldsGrid_rendersAndTogglesTools() {
        var selectedFilter = VisualWorldFilter.ALL
        var selectedMode = VisualWorldGridLayoutMode.ADAPTIVE_GRID
        var selectedWorld: AnimatedVisualWorld? = null
        var isPlaying = true
        var speed = 1.0f
        var tunedFreq: String? = null
        var syncedCdn = false

        val testState = VisualWorldsUiState()

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    AnimatedVisualWorldsGridSection(
                        state = testState,
                        onSelectFilter = { selectedFilter = it },
                        onSelectLayoutMode = { selectedMode = it },
                        onSelectWorld = { selectedWorld = it },
                        onTogglePlay = { isPlaying = !isPlaying },
                        onChangeSpeed = { speed = it },
                        onTuneFrequency = { tunedFreq = it },
                        onSyncCdn = { syncedCdn = true },
                        onAddCustomAsset = { _, _ -> },
                        onCopyText = { _, _ -> },
                    )
                }
            }
        }

        // Section is displayed
        composeRule.onNodeWithTag("animated_visual_worlds_section").assertIsDisplayed()
        composeRule.onNodeWithText("Story Realms & Kinetic Silhouettes").assertIsDisplayed()

        // Toggle Frequency Tuner tool
        composeRule.onNodeWithTag("toggle_frequency_tuner_tool_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("frequency_tuner_card").assertExists()
        composeRule.onNodeWithTag("frequency_wave_canvas").assertExists()

        // Toggle CDN Manager tool
        composeRule.onNodeWithTag("toggle_cdn_manager_tool_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("firebase_storage_sync_card").assertExists()
        composeRule.onNodeWithTag("sync_firebase_storage_btn").performScrollTo().performClick()
        assertTrue(syncedCdn)

        // Switch Layout Mode
        composeRule.onNodeWithTag("layout_mode_two_column_btn").performScrollTo().performClick()
        assertEquals(VisualWorldGridLayoutMode.TWO_COLUMN, selectedMode)

        // Switch Filter
        composeRule.onNodeWithTag("filter_chip_ANIMATED_GIFS").performClick()
        assertEquals(VisualWorldFilter.ANIMATED_GIFS, selectedFilter)

        // Click a world card
        composeRule.onNodeWithTag("world_card_citadel_432hz").performScrollTo().performClick()
        assertNotNull(selectedWorld)
        assertEquals("The Resonance Citadel", selectedWorld?.title)
    }

    @Test
    fun visualWorldPlayerDialog_displaysDetailsAndControls() {
        val sampleWorld = VisualWorldsUiState.defaultVisualWorlds().first()
        var playing = true
        var speed = 1.0f
        var copiedLabel: String? = null
        var dismissed = false

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                VisualWorldPlayerDialog(
                    world = sampleWorld,
                    isPlaying = playing,
                    playbackSpeed = speed,
                    onTogglePlay = { playing = !playing },
                    onChangeSpeed = { speed = it },
                    onCopyText = { label, _ -> copiedLabel = label },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("visual_world_player_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("The Resonance Citadel").assertIsDisplayed()
        composeRule.onNodeWithText("Arc I • Celestial Orbital Spire", substring = true).assertIsDisplayed()

        // Toggle Play/Pause
        composeRule.onNodeWithTag("toggle_play_pause_btn").performClick()
        assertFalse(playing)

        // Change Speed
        composeRule.onNodeWithTag("speed_chip_2.0").performScrollTo().performClick()
        assertEquals(2.0f, speed, 0.01f)

        // Copy Link
        composeRule.onNodeWithTag("copy_firebase_storage_url_btn").performClick()
        assertEquals("Firebase Storage URL", copiedLabel)

        // Close Dialog
        composeRule.onNodeWithTag("close_player_dialog_btn").performClick()
        assertTrue(dismissed)
    }
}
