package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.media.AnikaStudioAndMediaPipelineEngine
import com.example.media.MediaProductionCategory
import com.example.ui.components.AnikaStudioAndMediaSection
import com.example.ui.theme.AnikaTheme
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
@Config(sdk = [36])
class AnikaStudioAndMediaRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_media_studio_pipeline_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun studioMediaEngine_registersProjectsAndPayoutSplits() {
        val projects = AnikaStudioAndMediaPipelineEngine.loadProjects(context)
        assertEquals(3, projects.size)

        val updated = AnikaStudioAndMediaPipelineEngine.registerNewProject(
            context = context,
            title = "Galactic Cartoon Series Ep 1",
            category = MediaProductionCategory.CARTOON_ANIMATION,
            durationMinutes = 26,
            productionGrade = "MOVIE_GRADE_15",
            grossRevenueUsd = 200000.0,
        )

        assertEquals(4, updated.size)
        assertTrue(updated.any { it.title.contains("Galactic Cartoon") })

        val splits = AnikaStudioAndMediaPipelineEngine.loadSplits(context)
        assertTrue(splits.isNotEmpty())

        val bundle = AnikaStudioAndMediaPipelineEngine.generateStudioToolsWebsite()
        assertNotNull(bundle)
        assertTrue(bundle.indexHtml.contains("Anika Inc."))
        assertTrue(bundle.indexHtml.contains("Multi-Party Payout Split Schedule"))
        assertEquals(64, bundle.sha256.length)
        assertFalse(bundle.indexHtml.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun studioMediaSection_rendersAndSwitchesTabs() {
        composeRule.setContent {
            AnikaTheme {
                AnikaStudioAndMediaSection(
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("anika_studio_media_section").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_sm_payouts").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_sm_website").performClick()
        composeRule.waitForIdle()
    }
}
